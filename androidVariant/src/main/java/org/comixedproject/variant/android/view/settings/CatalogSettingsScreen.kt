/*
 * Variant - A digital comic book reading application for the iPad and Android tablets.
 * Copyright (C) 2026, The ComiXed Project
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package org.comixedproject.variant.android.view.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.comixedproject.variant.model.catalog.CatalogConfiguration
import org.comixedproject.variant.model.catalog.CatalogConnection
import org.comixedproject.variant.model.catalog.CatalogCredentials
import org.comixedproject.variant.viewmodel.CatalogSettingsViewModel
import org.koin.compose.koinInject

@Composable
fun CatalogSettingsScreen(
  modifier: Modifier = Modifier,
  viewModel: CatalogSettingsViewModel = koinInject(),
) {
  val state by viewModel.state.collectAsStateWithLifecycle()

  var editingConnection by remember { mutableStateOf<CatalogConnection?>(null) }
  var addingConnection by rememberSaveable { mutableStateOf(false) }
  var removingConnection by remember { mutableStateOf<CatalogConnection?>(null) }

  Column(
    modifier = modifier.fillMaxSize().padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
      Column {
        Text("Catalog connections", style = MaterialTheme.typography.headlineSmall)
        Text(
          "Manage the OPDS catalogs available to Variant.",
          style = MaterialTheme.typography.bodyMedium,
        )
      }
      Button(onClick = { addingConnection = true }) { Text("Add") }
    }

    if (state.connections.isEmpty()) {
      Text("No catalogs have been configured.", style = MaterialTheme.typography.bodyLarge)
    } else {
      LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        items(state.connections, key = { it.configuration.id }) { connection ->
          CatalogConnectionCard(
            connection = connection,
            onEdit = { editingConnection = connection },
            onRemove = { removingConnection = connection },
          )
        }
      }
    }
  }

  if (addingConnection) {
    CatalogConnectionEditor(
      onDismiss = { addingConnection = false },
      onSave = { configuration, credentials ->
        viewModel.saveConfiguration(configuration)
        if (credentials != null) {
          viewModel.saveCredentials(configuration.id, credentials)
        }
        addingConnection = false
      },
    )
  }

  editingConnection?.let { connection ->
    CatalogConnectionEditor(
      connection = connection,
      onDismiss = { editingConnection = null },
      onSave = { configuration, credentials ->
        viewModel.saveConfiguration(configuration)
        if (credentials != null) {
          viewModel.saveCredentials(configuration.id, credentials)
        }
        editingConnection = null
      },
      onRemoveCredentials = {
        viewModel.saveCredentials(connection.configuration.id, null)
        editingConnection = null
      },
    )
  }

  removingConnection?.let { connection ->
    AlertDialog(
      onDismissRequest = { removingConnection = null },
      title = { Text("Remove catalog?") },
      text = { Text("Remove ${connection.configuration.name} and its saved credentials?") },
      confirmButton = {
        TextButton(
          onClick = {
            viewModel.removeConnection(connection.configuration.id)
            removingConnection = null
          }
        ) {
          Text("Remove")
        }
      },
      dismissButton = { TextButton(onClick = { removingConnection = null }) { Text("Cancel") } },
    )
  }
}

@Composable
private fun CatalogConnectionCard(
  connection: CatalogConnection,
  onEdit: () -> Unit,
  onRemove: () -> Unit,
) {
  Card(modifier = Modifier.fillMaxWidth()) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Text(connection.configuration.name, style = MaterialTheme.typography.titleMedium)
      Text(connection.configuration.rootUrl, style = MaterialTheme.typography.bodyMedium)
      Text(
        if (connection.credentials != null) "Credentials configured" else "No credentials",
        style = MaterialTheme.typography.bodySmall,
      )
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = onEdit) { Text("Edit") }
        TextButton(onClick = onRemove) { Text("Remove") }
      }
    }
  }
}

@Composable
private fun CatalogConnectionEditor(
  connection: CatalogConnection? = null,
  onDismiss: () -> Unit,
  onSave: (CatalogConfiguration, CatalogCredentials?) -> Unit,
  onRemoveCredentials: (() -> Unit)? = null,
) {
  var name by
    rememberSaveable(connection?.configuration?.id) {
      mutableStateOf(connection?.configuration?.name.orEmpty())
    }
  var rootUrl by
    rememberSaveable(connection?.configuration?.id) {
      mutableStateOf(connection?.configuration?.rootUrl.orEmpty())
    }
  var username by
    rememberSaveable(connection?.configuration?.id) {
      mutableStateOf(connection?.credentials?.username.orEmpty())
    }
  var password by rememberSaveable(connection?.configuration?.id) { mutableStateOf("") }
  var error by rememberSaveable(connection?.configuration?.id) { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(if (connection == null) "Add catalog" else "Edit catalog") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          label = { Text("Name") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = rootUrl,
          onValueChange = { rootUrl = it },
          label = { Text("Catalog URL") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        Text("Optional credentials", style = MaterialTheme.typography.titleSmall)
        OutlinedTextField(
          value = username,
          onValueChange = { username = it },
          label = { Text("Username") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = password,
          onValueChange = { password = it },
          label = {
            Text(
              if (connection?.credentials != null) "New password (leave blank to keep current)"
              else "Password"
            )
          },
          singleLine = true,
          visualTransformation = PasswordVisualTransformation(),
          modifier = Modifier.fillMaxWidth(),
        )
        if (connection?.credentials != null && onRemoveCredentials != null) {
          TextButton(onClick = onRemoveCredentials) { Text("Remove saved credentials") }
        }
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
      }
    },
    confirmButton = {
      TextButton(
        onClick = {
          val cleanName = name.trim()
          val cleanUrl = rootUrl.trim()
          val cleanUsername = username.trim()

          val existingCredentials = connection?.credentials

          when {
            cleanName.isEmpty() -> error = "Enter a catalog name."
            cleanUrl.isEmpty() -> error = "Enter the catalog URL."
            (cleanUsername.isEmpty()) != password.isEmpty() ->
              error = "Enter both a username and password."
            existingCredentials != null &&
              password.isEmpty() &&
              cleanUsername != existingCredentials.username ->
              error = "Enter a new password when changing the username."
            else -> {
              val configuration =
                CatalogConfiguration(
                  id =
                    connection?.configuration?.id
                      ?: CatalogConfiguration(name = cleanName, rootUrl = cleanUrl).id,
                  name = cleanName,
                  rootUrl = cleanUrl,
                )
              val credentials =
                if (cleanUsername.isNotEmpty() && password.isNotEmpty()) {
                  CatalogCredentials(cleanUsername, password)
                } else {
                  null
                }
              onSave(configuration, credentials)
            }
          }
        }
      ) {
        Text("Save")
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
  )
}
