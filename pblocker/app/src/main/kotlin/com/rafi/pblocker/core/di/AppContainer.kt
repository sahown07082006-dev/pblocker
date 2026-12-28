package com.rafi.pblocker.core.di

import android.content.Context
import com.rafi.pblocker.core.storage.IntegrityGuard
import com.rafi.pblocker.core.storage.SecurePrefs
import com.rafi.pblocker.core.time.NtpTimeProvider
import com.rafi.pblocker.core.util.RingLogger
import com.rafi.pblocker.data.remote.HeartbeatClient
import com.rafi.pblocker.data.repository.BlocklistRepositoryImpl
import com.rafi.pblocker.data.repository.PolicyRepositoryImpl
import com.rafi.pblocker.domain.repository.BlocklistRepository
import com.rafi.pblocker.domain.repository.PolicyRepository
import com.rafi.pblocker.domain.usecase.EvaluateDomainUseCase
import com.rafi.pblocker.domain.usecase.RequestUnlockUseCase
import com.rafi.pblocker.engine.dpc.DevicePolicyController
import com.rafi.pblocker.engine.vpn.DnsCache
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class AppContainer(context: Context) {

    val appContext: Context = context.applicationContext

    val logger: RingLogger by lazy { RingLogger(maxEntries = 250) }

    val dnsCache: DnsCache by lazy { DnsCache() }

    val integrityGuard: IntegrityGuard by lazy { IntegrityGuard() }

    val prefs: SecurePrefs by lazy { SecurePrefs(appContext, integrityGuard) }

    val ntpTimeProvider: NtpTimeProvider by lazy { NtpTimeProvider(prefs, logger) }

    val policyRepository: PolicyRepository by lazy {
        PolicyRepositoryImpl(prefs, logger)
    }

    val blocklistRepository: BlocklistRepository by lazy {
        BlocklistRepositoryImpl(appContext, prefs, logger)
    }

    val evaluateDomainUseCase: EvaluateDomainUseCase by lazy {
        EvaluateDomainUseCase(policyRepository, blocklistRepository)
    }

    val requestUnlockUseCase: RequestUnlockUseCase by lazy {
        RequestUnlockUseCase(policyRepository, ntpTimeProvider)
    }

    val heartbeatClient: HeartbeatClient by lazy {
        HeartbeatClient(prefs, logger)
    }

    val devicePolicyController: DevicePolicyController by lazy {
        DevicePolicyController(appContext, policyRepository, logger)
    }

    @Volatile
    var onHighRiskPackageDetected: ((String) -> Unit)? = { pkg ->
        devicePolicyController.suspendHighRiskPackageIfOwner(pkg)
    }

    fun isDeviceOwnerActive(): Boolean = devicePolicyController.isDeviceOwnerActive()

    private val exceptionHandler = CoroutineExceptionHandler { _, throwable ->
        logger.error("Scope", "Unhandled background error", throwable)
    }

    val appScope: CoroutineScope by lazy {
        CoroutineScope(SupervisorJob() + Dispatchers.IO + exceptionHandler)
    }
}
