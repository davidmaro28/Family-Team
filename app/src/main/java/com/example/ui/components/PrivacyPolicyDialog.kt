package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

const val PRIVACY_CONTACT_EMAIL = "davidmaro28@gmail.com"

@Composable
fun PrivacyPolicyDialog(
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Outlined.PrivacyTip,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
        },
        title = {
            Text(
                text = "Política de privacidad y datos",
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "FamilyTeam recopila únicamente los datos mínimos imprescindibles para que puedas compartir el reparto de tareas con tu hogar.",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(12.dp),
                    )
                }

                PolicySection(
                    title = "1. Autenticación (OAuth)",
                    body = "El acceso usa Google Sign-In mediante OAuth (Jetpack Credential Manager y Firebase Authentication). No pedimos contraseñas, teléfonos ni permisos extra de tu cuenta de Google.",
                )
                PolicySection(
                    title = "2. Datos que se guardan",
                    body = "En tu hogar privado guardamos solo tu identificador de usuario, un nombre visible editable (sin guardar tu correo ni tu foto en la base de datos), tus tareas, tiempos, horarios laborales, excepciones, tareas extraordinarias, Family Points y, si los creas, perfiles infantiles sin cuenta (solo nombre, estrellas y metas).",
                )
                PolicySection(
                    title = "3. Análisis opcional con IA",
                    body = "Solo cuando pulsas «Analizar con IA», enviamos un resumen con los nombres visibles y totales de horas de la semana para generar consejos de equilibrio. No se envía tu correo ni datos de contacto.",
                )
                PolicySection(
                    title = "4. Sin publicidad ni rastreo",
                    body = "FamilyTeam no incluye anuncios, SDKs de seguimiento ni vende datos a terceros. El único permiso Android solicitado es acceso a Internet. La preferencia de tema día/noche se guarda únicamente en tu dispositivo.",
                )
                PolicySection(
                    title = "5. Eliminación de cuenta y datos",
                    body = "Puedes borrar tu cuenta y datos al instante desde la pestaña Hogar → «Eliminar mi cuenta y datos». También puedes solicitarlo por correo electrónico.",
                )
                PolicySection(
                    title = "6. Contacto del responsable",
                    body = "Para cualquier consulta o solicitud de privacidad escribe a $PRIVACY_CONTACT_EMAIL.",
                )

                Spacer(Modifier.height(4.dp))
                OutlinedButton(
                    onClick = {
                        val intent = Intent(Intent.ACTION_SENDTO).apply {
                            data = Uri.parse("mailto:$PRIVACY_CONTACT_EMAIL")
                            putExtra(Intent.EXTRA_SUBJECT, "Solicitud de privacidad o eliminación — FamilyTeam")
                        }
                        try {
                            context.startActivity(intent)
                        } catch (_: Exception) {
                            // No email client installed on device
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("privacy_contact_email_button"),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Icon(Icons.Outlined.Email, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Contactar por correo")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                modifier = Modifier.testTag("privacy_dialog_close_button"),
            ) {
                Text("Entendido")
            }
        },
    )
}

@Composable
private fun PolicySection(
    title: String,
    body: String,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
