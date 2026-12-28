package com.rafi.pblocker.engine.vpn

import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import com.rafi.pblocker.PBlockerApp
import com.rafi.pblocker.core.config.BlockerConstants
import com.rafi.pblocker.data.dns.KnownDohProviders
import com.rafi.pblocker.domain.model.FilterDecision
import com.rafi.pblocker.engine.guard.NotificationHelper
import com.rafi.pblocker.engine.guard.WatchdogScheduler
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.InetAddress
import java.util.concurrent.ExecutorService
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

class BlockerVpnService : VpnService() {

    private val runningFlag = AtomicBoolean(false)
    private var vpnInterface: ParcelFileDescriptor? = null
    private var readerThread: Thread? = null
    private var workerPool: ExecutorService? = null
    private val writeLock = Any()
    private val lastNotifUpdateMs = AtomicLong(0L)
    private val lastDohLogMs = AtomicLong(0L)

    private lateinit var forwarder: DnsForwarder

    override fun onCreate() {
        super.onCreate()
        val container = PBlockerApp.instance.container
        forwarder = DnsForwarder(
            protectSocket = { socket -> protect(socket) },
            logger = container.logger,
            dnsCache = container.dnsCache
        )
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action ?: ACTION_START
        val container = PBlockerApp.instance.container

        if (action == ACTION_STOP) {
            val forced = intent?.getBooleanExtra(EXTRA_FORCE_STOP, false) ?: false
            if (!forced && container.policyRepository.mode.value.isStrictOrHigher) {
                container.policyRepository.recordTamperEvent("Rejected VPN stop while in Strict/Lockdown")
                NotificationHelper.showSecurityAlert(
                    this,
                    "Stop Blocked",
                    "Cannot stop DNS Shield while Strict or Lockdown mode is active."
                )
                return START_STICKY
            }
            stopTunnel()
            stopSelf()
            return START_NOT_STICKY
        }

        startForegroundCompat()
        if (!runningFlag.get()) {
            startTunnel()
        }
        return START_STICKY
    }

    override fun onRevoke() {
        val container = PBlockerApp.instance.container
        container.policyRepository.recordTamperEvent("VPN disconnected or revoked by user/system")
        NotificationHelper.showSecurityAlert(
            this,
            "Shield Disconnected!",
            "PBlocker VPN was disconnected. Re-enable immediately (or enable Block connections without VPN)."
        )
        if (container.policyRepository.mode.value.isActive) {
            WatchdogScheduler.scheduleNext(this, 15_000L, wakeDevice = true)
            container.appScope.launch {
                container.heartbeatClient.sendAlert(
                    "VPN Shield Disconnected",
                    "VPN was disconnected while in ${container.policyRepository.mode.value.displayName} mode."
                )
            }
        }
        stopTunnel()
        super.onRevoke()
    }

    override fun onDestroy() {
        stopTunnel()
        super.onDestroy()
    }

    private fun startForegroundCompat() {
        val container = PBlockerApp.instance.container
        val notification = NotificationHelper.buildVpnNotification(
            this,
            container.policyRepository.mode.value,
            container.policyRepository.blockedCount.value
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                BlockerConstants.NOTIF_ID_VPN,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(BlockerConstants.NOTIF_ID_VPN, notification)
        }
    }

    private fun startTunnel() {
        val container = PBlockerApp.instance.container
        container.blocklistRepository.ensureLoaded()

        try {
            val builder = Builder()
                .setSession(getString(com.rafi.pblocker.R.string.vpn_service_name))
                .setMtu(BlockerConstants.VPN_MTU)
                .setBlocking(true)
                .addAddress(BlockerConstants.VPN_IPV4_ADDRESS, BlockerConstants.VPN_IPV4_PREFIX)
                .addDnsServer(BlockerConstants.VPN_IPV4_DNS)
                .addRoute(BlockerConstants.VPN_IPV4_DNS, 32)
                .addAddress(BlockerConstants.VPN_IPV6_ADDRESS, BlockerConstants.VPN_IPV6_PREFIX)
                .addDnsServer(BlockerConstants.VPN_IPV6_DNS)
                .addRoute(BlockerConstants.VPN_IPV6_DNS, 128)

            // Route unfiltered public DoH/DoT IPs into tunnel so they are filtered/dropped
            for (ip in KnownDohProviders.BYPASS_IPV4_SET) {
                runCatching { builder.addRoute(ip, 32) }
            }
            for (ip6 in KnownDohProviders.BYPASS_IPV6_PREFIXES) {
                runCatching { builder.addRoute(ip6, 128) }
            }

            // Exclude PBlocker itself to prevent routing loops
            runCatching { builder.addDisallowedApplication(packageName) }

            // Exclude Bangladeshi MFS & banking apps so they bypass VPN tunnel cleanly
            var bypassedCount = 0
            for (bankPkg in BlockerConstants.BANKING_VPN_BYPASS_PACKAGES) {
                runCatching {
                    builder.addDisallowedApplication(bankPkg)
                    bypassedCount++
                }
            }

            val tun = builder.establish()
            if (tun == null) {
                container.logger.error("VPN", "VpnService.Builder.establish() returned null")
                _isRunning.value = false
                return
            }

            vpnInterface = tun
            runningFlag.set(true)
            _isRunning.value = true
            workerPool = ThreadPoolExecutor(
                WORKER_THREADS,
                WORKER_THREADS,
                30L,
                TimeUnit.SECONDS,
                LinkedBlockingQueue()
            ).apply { allowCoreThreadTimeOut(true) }

            readerThread = Thread({ runPacketLoop(tun) }, "PBlocker-VPN-Loop").apply {
                isDaemon = true
                start()
            }
            container.logger.info("VPN", "DNS Shield active (IPv4+IPv6+DoH guard, $bypassedCount banking apps bypassed)")
        } catch (t: Throwable) {
            container.logger.error("VPN", "Failed to establish VPN tunnel", t)
            stopTunnel()
        }
    }

    private fun runPacketLoop(tun: ParcelFileDescriptor) {
        val input = FileInputStream(tun.fileDescriptor)
        val output = FileOutputStream(tun.fileDescriptor)
        val buffer = ByteArray(4096)

        try {
            while (runningFlag.get() && !Thread.currentThread().isInterrupted) {
                val readLen = input.read(buffer)
                if (readLen <= 0) {
                    if (readLen < 0) break
                    continue
                }
                val packetCopy = buffer.copyOf(readLen)
                val parsed = PacketParser.parse(packetCopy, readLen) ?: continue

                if (parsed.dstPort == BlockerConstants.DNS_PORT &&
                    parsed.protocol == PacketParser.PROTO_UDP &&
                    parsed.payloadLen > 0
                ) {
                    workerPool?.execute {
                        handleDnsPacket(parsed, output)
                    }
                    continue
                }

                val container = PBlockerApp.instance.container
                if (container.policyRepository.blockDohDot.value && isBypassEncryptedDnsFlow(parsed)) {
                    if (parsed.protocol == PacketParser.PROTO_TCP && parsed.version == 4) {
                        val rst = PacketParser.buildIpv4TcpRst(parsed)
                        if (rst != null) writePacket(output, rst)
                    }
                    val now = System.currentTimeMillis()
                    if (now - lastDohLogMs.get() > 10_000L && lastDohLogMs.compareAndSet(lastDohLogMs.get(), now)) {
                        val dstStr = PacketParser.formatIp(parsed.dstIp)
                        container.policyRepository.recordBlockedEvent("DoH/DoT bypass $dstStr:${parsed.dstPort}")
                        maybeRefreshNotification()
                    }
                }
            }
        } catch (_: Throwable) {
            // Expected when fd is closed on stopTunnel()
        } finally {
            if (runningFlag.get()) {
                stopTunnel()
            }
        }
    }

    private fun isBypassEncryptedDnsFlow(packet: PacketParser.IpPacket): Boolean {
        if (packet.dstPort == BlockerConstants.DOT_PORT) return true
        if (packet.dstPort == BlockerConstants.HTTPS_PORT) {
            val dstStr = PacketParser.formatIp(packet.dstIp)
            return dstStr in KnownDohProviders.BYPASS_IPV4_SET ||
                dstStr in KnownDohProviders.BYPASS_IPV6_PREFIXES
        }
        return false
    }

    private fun handleDnsPacket(packet: PacketParser.IpPacket, output: FileOutputStream) {
        val dnsRaw = packet.raw.copyOfRange(packet.payloadOffset, packet.payloadOffset + packet.payloadLen)
        val query = DnsPacketCodec.parseQuery(dnsRaw)

        if (query == null) {
            forwarder.forward(dnsRaw)?.let { reply ->
                writePacket(output, PacketParser.buildUdpReply(packet, reply))
            }
            return
        }

        val container = PBlockerApp.instance.container
        val decision = container.evaluateDomainUseCase.evaluate(query.domain)

        val responseDns: ByteArray? = when (decision) {
            is FilterDecision.Block -> {
                container.policyRepository.recordBlockedEvent("${query.domain} (${decision.reason})")
                maybeRefreshNotification()
                DnsPacketCodec.buildNxDomain(query)
            }

            is FilterDecision.SafeSearchRedirect -> {
                buildSafeSearchResponse(query, decision)
            }

            is FilterDecision.Allow -> {
                forwarder.forward(dnsRaw, query)
            }
        }

        if (responseDns != null) {
            writePacket(output, PacketParser.buildUdpReply(packet, responseDns))
        }
    }

    private fun buildSafeSearchResponse(
        query: DnsPacketCodec.DnsQuery,
        redirect: FilterDecision.SafeSearchRedirect
    ): ByteArray {
        return when (query.qType) {
            DnsPacketCodec.TYPE_A -> {
                val ipv4Bytes = redirect.staticIpv4?.let { InetAddress.getByName(it).address }
                    ?: forwarder.resolveSafeHostIpv4(redirect.targetHost)
                if (ipv4Bytes != null && ipv4Bytes.size == 4) {
                    DnsPacketCodec.buildAddressReply(query, DnsPacketCodec.TYPE_A, ipv4Bytes)
                } else {
                    DnsPacketCodec.buildNoData(query)
                }
            }

            DnsPacketCodec.TYPE_AAAA -> {
                val ipv6Bytes = redirect.staticIpv6?.let { InetAddress.getByName(it).address }
                if (ipv6Bytes != null && ipv6Bytes.size == 16) {
                    DnsPacketCodec.buildAddressReply(query, DnsPacketCodec.TYPE_AAAA, ipv6Bytes)
                } else {
                    DnsPacketCodec.buildNoData(query)
                }
            }

            DnsPacketCodec.TYPE_HTTPS, DnsPacketCodec.TYPE_SVCB -> {
                DnsPacketCodec.buildNoData(query)
            }

            else -> {
                forwarder.forward(query.rawQuery) ?: DnsPacketCodec.buildNoData(query)
            }
        }
    }

    private fun writePacket(output: FileOutputStream, data: ByteArray) {
        synchronized(writeLock) {
            runCatching {
                output.write(data)
                output.flush()
            }
        }
    }

    private fun maybeRefreshNotification() {
        val now = System.currentTimeMillis()
        val prev = lastNotifUpdateMs.get()
        if (now - prev >= 2000L && lastNotifUpdateMs.compareAndSet(prev, now)) {
            val container = PBlockerApp.instance.container
            NotificationHelper.updateVpnNotification(
                this,
                container.policyRepository.mode.value,
                container.policyRepository.blockedCount.value
            )
        }
    }

    private fun stopTunnel() {
        if (!runningFlag.getAndSet(false) && vpnInterface == null) return
        _isRunning.value = false
        readerThread?.interrupt()
        readerThread = null
        workerPool?.shutdownNow()
        workerPool = null
        runCatching { vpnInterface?.close() }
        vpnInterface = null
        PBlockerApp.instance.container.logger.info("VPN", "DNS Shield tunnel stopped")
    }

    companion object {
        const val ACTION_START = "com.rafi.pblocker.vpn.START"
        const val ACTION_STOP = "com.rafi.pblocker.vpn.STOP"
        const val EXTRA_FORCE_STOP = "extra_force_stop"
        private const val WORKER_THREADS = 4

        private val _isRunning = MutableStateFlow(false)
        val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

        fun start(context: Context) {
            val intent = Intent(context, BlockerVpnService::class.java).apply {
                action = ACTION_START
            }
            context.startForegroundService(intent)
        }

        fun stop(context: Context, force: Boolean = false) {
            val intent = Intent(context, BlockerVpnService::class.java).apply {
                action = ACTION_STOP
                putExtra(EXTRA_FORCE_STOP, force)
            }
            context.startService(intent)
        }
    }
}
