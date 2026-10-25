package uz.neopulsar.qarzbook.feature.upcoming

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.*
import uz.neopulsar.qarzbook.R
import uz.neopulsar.qarzbook.core.time.DateProvider
import uz.neopulsar.qarzbook.data.prefs.PreferencesRepository
import uz.neopulsar.qarzbook.domain.model.DebtStatus
import uz.neopulsar.qarzbook.domain.repository.*
import uz.neopulsar.qarzbook.ui.components.*
import uz.neopulsar.qarzbook.ui.model.*

@HiltViewModel
class UpcomingViewModel @Inject constructor(debts: DebtRepository, people: PersonRepository, preferences: PreferencesRepository, dates: DateProvider) : ViewModel() {
    val items = combine(debts.observeDebts(), people.observePeople(), preferences.preferences, dates.today) { records, contacts, prefs, today ->
        records.toItems(contacts.associateBy { it.id }, today, prefs.dueSoonDays)
            .filter { it.dueOn != null && it.status != DebtStatus.SETTLED }.sortedBy { it.dueOn }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}

@Composable
fun UpcomingScreen(onBack: () -> Unit, onOpenDebt: (Long) -> Unit, modifier: Modifier = Modifier, viewModel: UpcomingViewModel = hiltViewModel()) {
    val items by viewModel.items.collectAsStateWithLifecycle()
    Column(modifier.fillMaxSize()) {
        QarzBookHeader(stringResource(R.string.upcoming_title), onBack = onBack)
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp, 8.dp, 20.dp, 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item { Text(stringResource(R.string.upcoming_description), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            if (items == null) item { LoadingState() }
            else if (items!!.isEmpty()) item { EmptyState(stringResource(R.string.upcoming_empty), stringResource(R.string.upcoming_empty_body)) }
            else {
                val overdue = items!!.filter { it.status == DebtStatus.OVERDUE }
                val upcoming = items!!.filter { it.status != DebtStatus.OVERDUE }
                if (overdue.isNotEmpty()) item { SectionHeader(stringResource(R.string.home_overdue)) }
                items(overdue, key = { it.id }) { DebtCard(it, { onOpenDebt(it.id) }) }
                if (upcoming.isNotEmpty()) item { SectionHeader(stringResource(R.string.home_upcoming)) }
                items(upcoming, key = { it.id }) { DebtCard(it, { onOpenDebt(it.id) }) }
            }
        }
    }
}
