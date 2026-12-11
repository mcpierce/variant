/*
 * Variant - A digital comic book reading application for the iPad and Android tablets.
 * Copyright (C) 2026, The ComiXed Project
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <http://www.gnu.org/licenses\>
 */

import KMPObservableViewModelSwiftUI
import SwiftUI
import shared

struct CatalogSettingsView: View {
  @StateViewModel private var viewModel: CatalogSettingsViewModel =
    Koin.instance.get()

  @State private var editingConnection: CatalogConnection?
  @State private var isAddingConnection = false
  @State private var connectionToRemove: CatalogConnection?
  @State private var isConfirmingRemoval = false

  var body: some View {
    List {
      Section {
        if viewModel.state.connections.isEmpty {
          VStack(spacing: 12) {
            Image(systemName: "books.vertical")
              .font(.largeTitle)
              .foregroundStyle(.secondary)
            Text("No Catalogs Configured")
              .font(.headline)
            Text("Add an OPDS catalog to browse its comics.")
              .foregroundStyle(.secondary)
          }
          .frame(maxWidth: .infinity)
          .padding(.vertical, 32)
        } else {
          ForEach(viewModel.state.connections, id: \.configuration.id) { connection in
            Button {
              editingConnection = connection
            } label: {
              CatalogConnectionRow(connection: connection)
            }
            .buttonStyle(.plain)
            .swipeActions {
              Button(role: .destructive) {
                connectionToRemove = connection
                isConfirmingRemoval = true
              } label: {
                Label("Remove", systemImage: "trash")
              }
            }
          }
        }
      } header: {
        Text("OPDS Catalogs")
      } footer: {
        Text("Catalog credentials are stored securely on this device.")
      }
    }
    .navigationTitle("Catalogs")
    .toolbar {
      ToolbarItem(placement: .primaryAction) {
        Button {
          isAddingConnection = true
        } label: {
          Label("Add Catalog", systemImage: "plus")
        }
      }
    }
    .sheet(isPresented: $isAddingConnection) {
      NavigationStack {
        CatalogConnectionEditorView(
          connection: nil,
          onSave: saveConnection,
          onRemoveCredentials: removeCredentials
        )
      }
    }
    .sheet(
      isPresented: Binding(
        get: { editingConnection != nil },
        set: { if !$0 { editingConnection = nil } }
      )
    ) {
      if let connection = editingConnection {
        NavigationStack {
          CatalogConnectionEditorView(
            connection: connection,
            onSave: saveConnection,
            onRemoveCredentials: removeCredentials
          )
        }
      }
    }
    .confirmationDialog(
      "Remove Catalog?",
      isPresented: $isConfirmingRemoval,
      titleVisibility: .visible
    ) {
      Button("Remove", role: .destructive) {
        if let connection = connectionToRemove {
          viewModel.removeConnection(id: connection.configuration.id)
        }
        connectionToRemove = nil
      }
      Button("Cancel", role: .cancel) {
        connectionToRemove = nil
      }
    } message: {
      Text("This removes the catalog and its saved credentials from this device.")
    }
  }

  private func saveConnection(
    _ configuration: CatalogConfiguration,
    _ credentials: CatalogCredentials?
  ) {
    viewModel.saveConfiguration(configuration: configuration)
    if let credentials {
      viewModel.saveCredentials(
        id: configuration.id,
        credentials: credentials
      )
    }
  }

  private func removeCredentials(for id: String) {
    viewModel.saveCredentials(id: id, credentials: nil)
  }
}

private struct CatalogConnectionRow: View {
  let connection: CatalogConnection

  var body: some View {
    VStack(alignment: .leading, spacing: 5) {
      HStack {
        Text(connection.configuration.name)
          .font(.headline)

        Spacer()

        if connection.credentials != nil {
          Label("Credentials", systemImage: "lock.fill")
            .font(.caption)
            .foregroundStyle(.secondary)
        }
      }

      Text(connection.configuration.rootUrl)
        .font(.subheadline)
        .foregroundStyle(.secondary)
        .lineLimit(2)
        .textSelection(.enabled)
    }
    .padding(.vertical, 5)
    .contentShape(Rectangle())
  }
}

private struct CatalogConnectionEditorView: View {
  @Environment(\.dismiss) private var dismiss

  let connection: CatalogConnection?
  let onSave:
    (
      CatalogConfiguration,
      CatalogCredentials?
    ) -> Void
  let onRemoveCredentials: (String) -> Void

  @State private var name: String
  @State private var rootUrl: String
  @State private var username: String
  @State private var password = ""
  @State private var errorMessage: String?

  @State private var credentialsRemoved = false

  private var existingCredentials: CatalogCredentials? {
    credentialsRemoved ? nil : connection?.credentials
  }

  init(
    connection: CatalogConnection?,
    onSave:
      @escaping (
        CatalogConfiguration,
        CatalogCredentials?
      ) -> Void,
    onRemoveCredentials: @escaping (String) -> Void
  ) {
    self.connection = connection
    self.onSave = onSave
    self.onRemoveCredentials = onRemoveCredentials
    _name = State(initialValue: connection?.configuration.name ?? "")
    _rootUrl = State(initialValue: connection?.configuration.rootUrl ?? "")
    _username = State(initialValue: connection?.credentials?.username ?? "")
  }

  var body: some View {
    Form {
      Section("Catalog") {
        TextField("Name", text: $name)
          .textInputAutocapitalization(.words)

        TextField("Root URL", text: $rootUrl)
          .keyboardType(.URL)
          .textInputAutocapitalization(.never)
          .autocorrectionDisabled()
      }

      Section {
        TextField("Username", text: $username)
          .textInputAutocapitalization(.never)
          .autocorrectionDisabled()

        SecureField(
          existingCredentials == nil
            ? "Password"
            : "New password (leave blank to keep current)",
          text: $password
        )

        if existingCredentials != nil {
          Button("Remove Saved Credentials", role: .destructive) {
            guard let id = connection?.configuration.id else { return }
            onRemoveCredentials(id)
            credentialsRemoved = true
            username = ""
            password = ""
          }
        }
      } header: {
        Text("Optional Credentials")
      } footer: {
        Text(
          "Leave both fields blank for an unauthenticated catalog. Existing passwords are never displayed."
        )
      }

      if let errorMessage {
        Section {
          Text(errorMessage)
            .foregroundStyle(.red)
        }
      }
    }
    .navigationTitle(connection == nil ? "Add Catalog" : "Edit Catalog")
    .navigationBarTitleDisplayMode(.inline)
    .toolbar {
      ToolbarItem(placement: .cancellationAction) {
        Button("Cancel") { dismiss() }
      }

      ToolbarItem(placement: .confirmationAction) {
        Button("Save", action: save)
          .disabled(
            name.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty
              || rootUrl.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty
          )
      }
    }
  }

  private func save() {
    let cleanName = name.trimmingCharacters(in: .whitespacesAndNewlines)
    let cleanUrl = rootUrl.trimmingCharacters(in: .whitespacesAndNewlines)
    let cleanUsername = username.trimmingCharacters(in: .whitespacesAndNewlines)

    guard !cleanName.isEmpty, !cleanUrl.isEmpty else {
      errorMessage = "A catalog name and root URL are required."
      return
    }

    let newCredentials: CatalogCredentials?

    if password.isEmpty {
      if let existingCredentials,
        cleanUsername != existingCredentials.username
      {
        errorMessage = "Enter a new password when changing the username."
        return
      }

      if existingCredentials != nil && cleanUsername.isEmpty {
        errorMessage = "Use Remove Saved Credentials to clear the credentials."
        return
      }

      newCredentials = nil
    } else {
      guard !cleanUsername.isEmpty else {
        errorMessage = "A username is required when entering a password."
        return
      }

      newCredentials = CatalogCredentials(
        username: cleanUsername,
        password: password
      )
    }

    let configuration = CatalogConfiguration(
      id: connection?.configuration.id ?? UUID().uuidString,
      name: cleanName,
      rootUrl: cleanUrl
    )

    onSave(configuration, newCredentials)
    dismiss()
  }
}

