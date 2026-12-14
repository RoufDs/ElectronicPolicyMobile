package org.tlife.electronicpolicy.feature.policy.presentation.info

import com.arkivanov.mvikotlin.core.store.Reducer
import com.arkivanov.mvikotlin.core.store.Store
import org.tlife.electronicpolicy.core.resources.ErrorUi

/** The tabs of the policy information screen (V6 13-15). Payment exists only for OL and IPA policies. */
enum class InfoTab { Policy, Insured, Beneficiary, Coverage, Payment }

/** V6 13, 14, 15: policy details in tabs, plus the E-Policy / E-Certificate download. */
interface PolicyInfoStore : Store<PolicyInfoStore.Intent, PolicyInfoStore.State, PolicyInfoStore.Label> {
    sealed interface Intent {
        data object Retry : Intent

        data class SelectTab(val index: Int) : Intent

        data object Download : Intent

        data object DismissDownload : Intent

        data object SaveFile : Intent
    }

    data class State(
        val isLoading: Boolean = true,
        val error: ErrorUi? = null,
        val info: PolicyInfoUi? = null,
        /** Index into [PolicyInfoUi.tabs]. */
        val selectedTab: Int = 0,
        val download: DownloadState = DownloadState.Hidden,
    ) {
        val currentTab: InfoTab?
            get() = info?.tabs?.let { it.getOrNull(selectedTab) ?: it.firstOrNull() }
    }

    sealed interface Label {
        /** The file was saved (simulated: no file is written yet). */
        data object FileSaved : Label
    }
}

sealed interface DownloadState {
    data object Hidden : DownloadState

    data object Preparing : DownloadState

    data class Ready(val fileName: String, val passwordExample: String) : DownloadState

    data class Failed(val error: ErrorUi) : DownloadState
}

/** Detail of one policy, formatted for display (money and dates done in the Executor). */
data class PolicyInfoUi(
    val isGroup: Boolean,
    val certificate: String?,
    val tabs: List<InfoTab>,
    val general: GeneralUi,
    val insured: InsuredUi,
    val beneficiaries: List<BeneficiaryUi>,
    val riders: List<RiderUi>,
    val payment: PaymentUi?,
    val asOf: String,
)

data class GeneralUi(
    val number: String,
    val certificate: String?,
    val plan: String,
    val start: String,
    val end: String,
    val term: String,
    val payTerm: String,
    val sumAssured: String,
    val inForce: Boolean,
    val agentName: String,
    val taxRight: String,
)

data class InsuredUi(
    val name: String,
    val holder: String?,
    val payer: String?,
    val showPayer: Boolean,
    val family: List<String>,
)

data class BeneficiaryUi(val name: String, val relation: String, val share: String)

/** [premium] is null when the premium is not shown for this policy type (group life). */
data class RiderUi(val name: String, val sumAssured: String, val premium: String?, val end: String)

data class PaymentUi(val totalPremium: String, val mode: String, val channel: String, val nextDue: String)

internal sealed interface PolicyInfoMsg {
    data object Loading : PolicyInfoMsg

    data class Loaded(val info: PolicyInfoUi) : PolicyInfoMsg

    data class Failed(val error: ErrorUi) : PolicyInfoMsg

    data class TabSelected(val index: Int) : PolicyInfoMsg

    data object DownloadPreparing : PolicyInfoMsg

    data class DownloadReady(val fileName: String, val passwordExample: String) : PolicyInfoMsg

    data class DownloadFailed(val error: ErrorUi) : PolicyInfoMsg

    data object DownloadDismissed : PolicyInfoMsg
}

internal object PolicyInfoReducer : Reducer<PolicyInfoStore.State, PolicyInfoMsg> {
    override fun PolicyInfoStore.State.reduce(msg: PolicyInfoMsg): PolicyInfoStore.State =
        when (msg) {
            PolicyInfoMsg.Loading -> copy(isLoading = true, error = null)
            is PolicyInfoMsg.Loaded -> copy(isLoading = false, error = null, info = msg.info)
            is PolicyInfoMsg.Failed -> copy(isLoading = false, error = msg.error)
            is PolicyInfoMsg.TabSelected -> copy(selectedTab = msg.index)
            PolicyInfoMsg.DownloadPreparing -> copy(download = DownloadState.Preparing)
            is PolicyInfoMsg.DownloadReady -> copy(download = DownloadState.Ready(msg.fileName, msg.passwordExample))
            is PolicyInfoMsg.DownloadFailed -> copy(download = DownloadState.Failed(msg.error))
            PolicyInfoMsg.DownloadDismissed -> copy(download = DownloadState.Hidden)
        }
}
