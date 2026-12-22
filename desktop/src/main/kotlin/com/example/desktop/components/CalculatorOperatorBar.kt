package com.example.desktop.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.desktop.theme.JetBrainsMonoFontFamily
import com.example.desktop.theme.LocalRadixColors
import com.example.domain.CalcOperator

@Composable
fun CalculatorOperatorBar(
    onOperatorTap: (CalcOperator) -> Unit,
    onSqrtTap: () -> Unit,
    onDecimalPointTap: () -> Unit,
    onParenthesisTap: () -> Unit,
    onEqualsTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(
                CalcOperator.ADD,
                CalcOperator.SUB,
                CalcOperator.MUL,
                CalcOperator.DIV
            ).forEach { op ->
                OperatorKey(
                    label = op.displaySymbol,
                    onClick = { onOperatorTap(op) },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                )
            }
            OperatorKey(
                label = "√",
                onClick = onSqrtTap,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            OperatorKey(
                label = CalcOperator.MOD.displaySymbol,
                onClick = { onOperatorTap(CalcOperator.MOD) },
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
            )
            OperatorKey(
                label = CalcOperator.POW.displaySymbol,
                onClick = { onOperatorTap(CalcOperator.POW) },
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
            )
            OperatorKey(
                label = ".",
                onClick = onDecimalPointTap,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
            )
            OperatorKey(
                label = "( )",
                onClick = onParenthesisTap,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
            )
            EqualsKey(
                onClick = onEqualsTap,
                modifier = Modifier
                    .weight(1.1f)
                    .height(48.dp)
            )
        }
    }
}

@Composable
private fun OperatorKey(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extendedColors = LocalRadixColors.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, extendedColors.cardBorder),
        modifier = modifier
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
        }
    }
}

@Composable
private fun EqualsKey(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = "=",
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimary
            )
        }
    }
}
