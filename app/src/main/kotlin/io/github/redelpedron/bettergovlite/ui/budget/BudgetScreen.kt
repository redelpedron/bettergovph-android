package io.github.redelpedron.bettergovlite.ui.budget

import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewModelScope
import io.github.redelpedron.bettergovlite.R
import io.github.redelpedron.bettergovlite.data.BetterGovApi
import io.github.redelpedron.bettergovlite.data.Budget
import io.github.redelpedron.bettergovlite.data.OfflineData
import io.github.redelpedron.bettergovlite.data.Special
import io.github.redelpedron.bettergovlite.data.apiCall
import io.github.redelpedron.bettergovlite.ui.common.CampaignStrip
import io.github.redelpedron.bettergovlite.ui.common.ErrorBox
import io.github.redelpedron.bettergovlite.ui.common.LoaderViewModel
import io.github.redelpedron.bettergovlite.ui.common.LoadingBox
import io.github.redelpedron.bettergovlite.ui.common.Page
import io.github.redelpedron.bettergovlite.ui.common.QueryViewModel
import io.github.redelpedron.bettergovlite.ui.common.SectionCard
import io.github.redelpedron.bettergovlite.ui.common.UiState
import io.github.redelpedron.bettergovlite.ui.common.openUrl
import io.github.redelpedron.bettergovlite.ui.common.toUiState
import io.github.redelpedron.bettergovlite.ui.theme.EdRule
import io.github.redelpedron.bettergovlite.ui.theme.JetBrainsMono
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import io.github.redelpedron.bettergovlite.ui.common.HeroBand
import io.github.redelpedron.bettergovlite.ui.common.SubPageBack
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import io.github.redelpedron.bettergovlite.ui.common.LinkKind
import io.github.redelpedron.bettergovlite.ui.common.TextWithIcon
import io.github.redelpedron.bettergovlite.ui.common.HeroPending

/**
 * The People's Budget hub. The stage tracker starts from the copy bundled in
 * the app and moves to the site's current list once read; each special
 * section loads, fails and hides on its own (docs/DESIGN.md).
 */
class BudgetViewModel(private val api: BetterGovApi, private val offline: OfflineData) : ViewModel() {

    private val _stages = MutableStateFlow<Budget.Stages?>(null)
    val stages: StateFlow<Budget.Stages?> = _stages.asStateFlow()

    private val _changesEntry = MutableStateFlow(Special.Availability.Hidden)
    val changesEntry: StateFlow<Special.Availability> = _changesEntry.asStateFlow()

    private val _changes = MutableStateFlow<UiState<Special.Snapshot<Budget.ChangesList>>>(UiState.Idle)
    val changes: StateFlow<UiState<Special.Snapshot<Budget.ChangesList>>> = _changes.asStateFlow()

    init {
        viewModelScope.launch {
            apiCall { offline.budgetStages() }.onSuccess { if (_stages.value == null) _stages.value = it }
            api.budgetStages()?.let { _stages.value = it.value }
        }
        viewModelScope.launch { _changesEntry.value = apiCall { api.budgetChangesAvailability() }.getOrDefault(Special.Availability.Hidden) }
    }

    /** Loads the changes list on first open (it is a few MB), and again on retry. */
    fun loadChanges(force: Boolean = false) {
        if (!force && (_changes.value is UiState.Success || _changes.value == UiState.Loading)) return
        _changes.value = UiState.Loading
        viewModelScope.launch {
            _changes.value = apiCall { api.budgetChanges() }.toUiState()
            // A list that loaded means the entry can show, even if the first check could not reach the site.
            val s = _changes.value
            if (s is UiState.Success && _changesEntry.value == Special.Availability.Hidden) {
                _changesEntry.value = when (s.data.status) {
                    Special.Status.Live -> Special.Availability.Live
                    Special.Status.Offline -> Special.Availability.Offline
                    Special.Status.Archived -> Special.Availability.Archived
                }
            }
        }
    }
}

private enum class BudgetPage { Hub, Changes, Gaa, Nep, House, Hearings }

@Composable
fun BudgetScreen(vm: BudgetViewModel, api: BetterGovApi, modifier: Modifier = Modifier) {
    var page by rememberSaveable { mutableStateOf(BudgetPage.Hub) }
    // A department opened from the enacted budgets, with the year it was opened at.
    var gaaDept by rememberSaveable { mutableStateOf<String?>(null) }
    var nepDept by rememberSaveable { mutableStateOf<String?>(null) }
    // Within the House bill: "districts", or a program key with an optional "|group".
    var houseView by rememberSaveable { mutableStateOf<String?>(null) }
    var hearingId by rememberSaveable { mutableStateOf<String?>(null) }
    SubPageBack(enabled = page != BudgetPage.Hub) {
        when {
            page == BudgetPage.Gaa && gaaDept != null -> gaaDept = null
            page == BudgetPage.Nep && nepDept != null -> nepDept = null
            page == BudgetPage.House && houseView != null -> houseView = null
            page == BudgetPage.Hearings && hearingId != null -> hearingId = null
            else -> page = BudgetPage.Hub
        }
    }
    // Each page keeps its scroll while a page opened from it is showing.
    val pages = rememberSaveableStateHolder()
    pages.SaveableStateProvider(listOf(page.name, gaaDept, nepDept, houseView, hearingId).joinToString("/")) {
    when (page) {
        BudgetPage.Hub -> Hub(
            vm,
            modifier,
            openChanges = {
                vm.loadChanges()
                page = BudgetPage.Changes
            },
            openGaa = { page = BudgetPage.Gaa },
            openNep = { page = BudgetPage.Nep },
            openHouse = { page = BudgetPage.House },
            openHearings = { page = BudgetPage.Hearings },
        )
        BudgetPage.Changes -> when (val s = vm.changes.collectAsState().value) {
            UiState.Idle, UiState.Loading, is UiState.Failure -> HeroPending(s, { vm.loadChanges(force = true) }, modifier)
            is UiState.Success -> ChangesListScreen(s.data, modifier)
        }
        BudgetPage.Gaa -> {
            val gaa = viewModel(key = "gaa") { GaaViewModel(api) }
            val search = viewModel(key = "gaa-search") {
                QueryViewModel<Int, Budget.GaaProgram>(Budget.GAA_YEARS.last(), 2) { q, year -> api.gaaSearch(q, year) }
            }
            val dept = gaaDept
            if (dept == null) {
                GaaScreen(gaa, search, openDepartment = { gaaDept = it }, modifier = modifier)
            } else {
                val year = gaa.year.collectAsState().value
                GaaDepartmentScreen(viewModel(key = "gaa-dept-$dept") { GaaDepartmentViewModel(api, dept, year) }, dept, modifier)
            }
        }
        BudgetPage.Nep -> {
            val dept = nepDept
            if (dept == null) {
                NepScreen(viewModel(key = "nep") { LoaderViewModel { api.nepOverview() } }, openDepartment = { nepDept = it }, modifier = modifier)
            } else {
                NepDepartmentScreen(viewModel(key = "nep-dept-$dept") { LoaderViewModel { api.nepDepartment(dept) } }, dept, modifier)
            }
        }
        BudgetPage.House -> {
            val overview = viewModel(key = "house") { LoaderViewModel { api.hgabOverview() } }
            val view = houseView
            when {
                view == null -> HouseScreen(
                    overview,
                    openProjects = { houseView = it },
                    openDistricts = { houseView = "districts" },
                    modifier = modifier,
                )
                view == "districts" -> HouseDistrictsScreen(
                    viewModel(key = "house-districts") {
                        HouseDistrictsVm("hgab3") { q, sort, offset ->
                            api.hgabDistricts(q, sort, offset).let { Page(it.data.districts, it.data.total, it.data.nextOffset, it.disclaimers) }
                        }
                    },
                    modifier,
                )
                else -> {
                    val key = view.substringBefore('|')
                    val group = view.substringAfter('|', "").ifEmpty { null }
                    val title = (overview.state.collectAsState().value as? UiState.Success)?.data?.data?.datasets
                        ?.firstOrNull { it.key == key }?.label ?: stringResource(R.string.house_title)
                    HouseProjectsScreen(
                        viewModel(key = "house-projects-$view") {
                            HouseProjectsVm(HouseFilter(group = group)) { q, f, offset ->
                                api.hgabProjects(key, q, f.group, f.sort, offset).let { Page(it.data.rows, it.data.total, it.data.nextOffset, it) }
                            }
                        },
                        title,
                        modifier,
                    )
                }
            }
        }
        BudgetPage.Hearings -> {
            val list = viewModel(key = "hearings") {
                HearingsVm(Unit) { q, _, offset ->
                    val rows = api.hearings(q, offset)
                    Page(rows, null, if (rows.size == 50) offset + rows.size else null, Unit)
                }
            }
            val id = hearingId
            if (id == null) {
                HearingsScreen(list, open = { hearingId = it.videoId }, modifier = modifier)
            } else {
                val hearing = list.state.collectAsState().value.items.firstOrNull { it.videoId == id }
                HearingScreen(viewModel(key = "hearing-$id") { LoaderViewModel { api.hearingTopics(id) } }, hearing, id, modifier)
            }
        }
    }
}
}

private data class Link(val title: String, val blurb: String, val path: String)

/** The site's sections the app doesn't show natively yet; each opens on budget.bettergov.ph. */
private val siteLinks = listOf(
    Link("Senate 2027", "The Senate Finance Committee's report.", "/senate/2027"),
    Link("Citizen reports", "Reports from citizens on projects.", "/citizen-reports"),
    Link("Learn", "How the national budget works.", "/learn"),
    Link("Glossary", "Budget terms, explained.", "/glossary"),
)

@Composable
private fun Hub(
    vm: BudgetViewModel,
    modifier: Modifier,
    openChanges: () -> Unit,
    openGaa: () -> Unit,
    openNep: () -> Unit,
    openHouse: () -> Unit,
    openHearings: () -> Unit,
) {
    val context = LocalContext.current
    val stages by vm.stages.collectAsState()
    val changesEntry by vm.changesEntry.collectAsState()
    LazyColumn(modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item(key = "strip") { CampaignStrip(stringResource(R.string.budget_campaign_strip), changesEntry, openChanges) }
        item(key = "intro") { HeroBand(subtitle = stringResource(R.string.budget_intro)) }
        stages?.let { s -> item(key = "stages") { StageCard(s) { context.openUrl(Budget.SITE + it) } } }
        if (changesEntry != Special.Availability.Hidden) {
            item(key = "changes") {
                SectionCard(stringResource(R.string.budget_section_campaign)) {
                    LinkRow(
                        stringResource(R.string.budget_campaign_title),
                        stringResource(R.string.budget_campaign_blurb),
                        native = true,
                        onClick = openChanges,
                    )
                }
            }
        }
        item(key = "native") {
            SectionCard(stringResource(R.string.budget_section_browse)) {
                LinkRow(stringResource(R.string.house_title), stringResource(R.string.house_blurb), native = true, onClick = openHouse)
                HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                LinkRow(stringResource(R.string.nep_title), stringResource(R.string.nep_blurb), native = true, onClick = openNep)
                HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                LinkRow(stringResource(R.string.gaa_title), stringResource(R.string.gaa_blurb), native = true, onClick = openGaa)
                HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                LinkRow(stringResource(R.string.hearings_title), stringResource(R.string.hearings_blurb), native = true, onClick = openHearings)
            }
        }
        item(key = "site") {
            SectionCard(stringResource(R.string.budget_section_site)) {
                siteLinks.forEachIndexed { i, l ->
                    if (i > 0) HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    LinkRow(l.title, l.blurb, native = false) { context.openUrl(Budget.SITE + l.path) }
                }
            }
        }
        item(key = "credit") {
            Text(
                stringResource(R.string.budget_credit),
                Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun LinkRow(title: String, blurb: String, native: Boolean, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        TextWithIcon(title, if (native) LinkKind.Inside else LinkKind.External, MaterialTheme.typography.titleSmall)
        Text(blurb, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/**
 * Where the budget is, as on the site's NEP overview: a dot per stage,
 * filled up to the current one, with the current stage named and described.
 */
@Composable
private fun StageCard(s: Budget.Stages, open: (String) -> Unit) {
    val current = s.current
    val primary = MaterialTheme.colorScheme.primary
    val idle = EdRule
    OutlinedCard(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row {
            Column(Modifier.padding(horizontal = 12.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    stringResource(R.string.budget_stage_tag, s.year?.toString() ?: "").uppercase(),
                    fontFamily = JetBrainsMono,
                    fontSize = 11.sp,
                    letterSpacing = 1.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (current != null) {
                    Text(current.name, style = MaterialTheme.typography.titleLarge)
                    Text(current.meta, style = MaterialTheme.typography.bodyMedium)
                } else if (s.stages.all { it.done }) {
                    Text(s.stages.last().name, style = MaterialTheme.typography.titleLarge)
                }
                Spacer(Modifier.height(4.dp))
                Row(Modifier.fillMaxWidth()) {
                    s.stages.forEachIndexed { i, st ->
                        val reached = st.done || st.current
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Row(Modifier.fillMaxWidth().height(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                val leftOn = i > 0 && reached
                                val rightOn = i < s.stages.lastIndex && st.done
                                Box(Modifier.weight(1f).height(2.dp).background(if (i == 0) Color.Transparent else if (leftOn) primary else idle))
                                Box(
                                    Modifier.size(12.dp).clip(CircleShape)
                                        .background(if (st.done) primary else if (st.current) Color.White else Color.White)
                                        .then(
                                            if (st.done) {
                                                Modifier
                                            } else {
                                                Modifier.background(if (st.current) primary else idle, CircleShape)
                                                    .padding(2.dp).background(Color.White, CircleShape)
                                            },
                                        ),
                                )
                                Box(Modifier.weight(1f).height(2.dp).background(if (i == s.stages.lastIndex) Color.Transparent else if (rightOn) primary else idle))
                            }
                            Text(
                                st.short,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (st.current) FontWeight.Bold else FontWeight.Normal,
                                color = if (st.current) primary else if (reached) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                            )
                            if (st.current) {
                                Text(st.`when`, fontFamily = JetBrainsMono, fontSize = 10.sp, color = primary)
                            }
                        }
                    }
                }
                current?.to?.let { path ->
                    Spacer(Modifier.height(4.dp))
                    TextWithIcon(
                        stringResource(R.string.budget_stage_open, current.name),
                        LinkKind.External,
                        MaterialTheme.typography.labelLarge,
                        Modifier.minimumInteractiveComponentSize().clip(MaterialTheme.shapes.small).background(primary).clickable { open(path) }
                            .padding(horizontal = 14.dp, vertical = 9.dp),
                        MaterialTheme.colorScheme.onPrimary,
                    )
                }
            }
        }
    }
}
