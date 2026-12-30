package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ParcSpool
import com.example.data.ParcStatus
import com.example.data.WeldJoint
import com.example.ui.theme.ApprovedGreen
import com.example.ui.theme.ElectricCyanLight
import com.example.ui.theme.IndustrialNavy600
import com.example.ui.theme.IndustrialNavy700
import com.example.ui.theme.IndustrialNavy800
import com.example.ui.theme.IndustrialNavy900
import com.example.ui.theme.RejectRed
import com.example.ui.theme.WeldAmber

private val MutedText = Color(0xFF94A3B8)

private val ParcStatus.color: Color
    get() = when (this) {
        ParcStatus.REPAIR -> RejectRed
        ParcStatus.PENDING_NDT -> WeldAmber
        ParcStatus.IN_PROGRESS -> ElectricCyanLight
        ParcStatus.NO_OPEN_POINT -> ApprovedGreen
    }

@Composable
fun ParcScreen(
    viewModel: WeldViewModel,
    onSelectJoint: (WeldJoint) -> Unit,
    modifier: Modifier = Modifier
) {
    val spools by viewModel.parcSpools.collectAsStateWithLifecycle()
    val results by viewModel.parcResults.collectAsStateWithLifecycle()
    val query by viewModel.parcQuery.collectAsStateWithLifecycle()
    val statusFilter by viewModel.parcStatusFilter.collectAsStateWithLifecycle()

    ParcContent(
        spools = spools,
        results = results,
        query = query,
        statusFilter = statusFilter,
        onQueryChange = viewModel::setParcQuery,
        onStatusFilterChange = viewModel::setParcStatusFilter,
        onSelectJoint = onSelectJoint,
        modifier = modifier
    )
}

@Composable
fun ParcContent(
    spools: List<ParcSpool>,
    results: List<ParcSpool>,
    query: String,
    statusFilter: ParcStatus?,
    onQueryChange: (String) -> Unit,
    onStatusFilterChange: (ParcStatus?) -> Unit,
    onSelectJoint: (WeldJoint) -> Unit,
    modifier: Modifier = Modifier
) {
    var expandedKey by rememberSaveable { mutableStateOf<String?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(IndustrialNavy900)
            .padding(horizontal = 16.dp)
            .testTag("parc_screen")
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp)
                .testTag("parc_search"),
            placeholder = { Text("539 3 7 ou n° ISO / spool", color = MutedText) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = ElectricCyanLight) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(Icons.Default.Clear, contentDescription = "Effacer", tint = MutedText)
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                focusedBorderColor = ElectricCyanLight,
                unfocusedBorderColor = IndustrialNavy600,
                cursorColor = ElectricCyanLight
            )
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(top = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StatusChip("Tous", spools.size, statusFilter == null, ElectricCyanLight, "parc_filter_ALL") {
                onStatusFilterChange(null)
            }
            ParcStatus.entries.forEach { status ->
                StatusChip(
                    label = status.label,
                    count = spools.count { it.status == status },
                    selected = statusFilter == status,
                    color = status.color,
                    tag = "parc_filter_${status.name}"
                ) { onStatusFilterChange(if (statusFilter == status) null else status) }
            }
        }

        Text(
            text = "État calculé depuis les joints importés. TMT, DWR, release et emplacement ne sont pas dans cette base.",
            color = MutedText,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            modifier = Modifier.padding(vertical = 6.dp)
        )

        if (results.isEmpty()) {
            Text(
                text = if (spools.isEmpty()) "Aucun spool : importez d'abord la base dans WDB Sync." else "Aucun spool trouvé.",
                color = Color.White,
                fontSize = 14.sp,
                modifier = Modifier
                    .padding(vertical = 24.dp)
                    .testTag("parc_empty")
            )
        } else {
            LazyColumn(
                modifier = Modifier.testTag("parc_list"),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(results, key = { it.key }) { spool ->
                    ParcSpoolCard(
                        spool = spool,
                        expanded = expandedKey == spool.key,
                        onToggle = { expandedKey = if (expandedKey == spool.key) null else spool.key },
                        onSelectJoint = onSelectJoint
                    )
                }
                item { Spacer(modifier = Modifier.height(6.dp)) }
            }
        }
    }
}

@Composable
private fun StatusChip(
    label: String,
    count: Int,
    selected: Boolean,
    color: Color,
    tag: String,
    onClick: () -> Unit
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text("$label ($count)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold) },
        modifier = Modifier.testTag(tag),
        colors = FilterChipDefaults.filterChipColors(
            containerColor = IndustrialNavy800,
            labelColor = color,
            selectedContainerColor = color,
            selectedLabelColor = IndustrialNavy900
        )
    )
}

@Composable
private fun ParcSpoolCard(
    spool: ParcSpool,
    expanded: Boolean,
    onToggle: () -> Unit,
    onSelectJoint: (WeldJoint) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = IndustrialNavy800)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClickLabel = if (expanded) "Masquer les joints" else "Voir les joints", onClick = onToggle)
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = spool.spoolNumber.ifBlank { "Sans n° de spool" },
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Surface(shape = RoundedCornerShape(6.dp), color = spool.status.color.copy(alpha = 0.2f)) {
                    Text(
                        text = spool.status.label,
                        color = spool.status.color,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            Text(
                text = spool.isoNumber.ifBlank { "Sans n° d'isométrie" },
                color = ElectricCyanLight,
                fontSize = 13.sp
            )
            Text(
                text = buildList {
                    add("${spool.joints.size} joint(s)")
                    if (spool.repairCount > 0) add("${spool.repairCount} à réparer")
                    if (spool.pendingNdtCount > 0) add("${spool.pendingNdtCount} CND en attente")
                }.joinToString(" · "),
                color = MutedText,
                fontSize = 12.sp
            )
        }

        if (expanded) {
            spool.joints.forEach { joint ->
                HorizontalDivider(color = IndustrialNavy700)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectJoint(joint) }
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                        .testTag("parc_joint_${joint.id}"),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = joint.jointNumber.ifBlank { "Sans n° de joint" },
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = when {
                            joint.isRepairRequired -> ParcStatus.REPAIR.label
                            joint.isPendingNdt -> ParcStatus.PENDING_NDT.label
                            joint.status != "COMPLETED" -> ParcStatus.IN_PROGRESS.label
                            else -> "—"
                        },
                        color = MutedText,
                        fontSize = 13.sp
                    )
                }
            }
        }
    }
}
