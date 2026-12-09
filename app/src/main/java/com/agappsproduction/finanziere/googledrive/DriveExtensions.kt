package com.agappsproduction.finanziere.googledrive

/*
 * Parts derived from a Google LLC sample, Copyright 2019 Google LLC
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

import com.google.api.client.http.ByteArrayContent
import com.google.api.services.drive.Drive
import com.google.api.services.drive.model.File
import com.google.api.services.drive.model.FileList

const val DRIVE_FOLDER_MIME_TYPE = "application/vnd.google-apps.folder"

private fun String.escapeForDriveQuery() = replace("\\", "\\\\").replace("'", "\\'")

/**
 * Looks up the backup folder by [folderName] (ignoring trashed ones) and creates it if it does not exist yet.
 *
 * @return the id of the folder
 */
fun Drive.fetchOrCreateFolder(folderName: String): String {
    val existing = files().list()
            .setSpaces("drive")
            .setQ("name = '${folderName.escapeForDriveQuery()}' and mimeType = '$DRIVE_FOLDER_MIME_TYPE' and trashed = false")
            .setFields("files(id)")
            .setPageSize(1)
            .execute()
            .files
            ?.firstOrNull()
    if (existing != null) {
        return existing.id
    }
    val metadata = File().apply {
        name = folderName
        mimeType = DRIVE_FOLDER_MIME_TYPE
    }
    return files().create(metadata)
            .setFields("id")
            .execute()
            .id
}

/**
 * Creates the file [fileName] with [content] inside the folder [folderId] in a single request.
 *
 * @return the id of the new file
 */
fun Drive.uploadFile(folderId: String, fileName: String, mimeType: String, content: ByteArray): String {
    val metadata = File().apply {
        name = fileName
        parents = listOf(folderId)
        this.mimeType = mimeType
    }
    return files().create(metadata, ByteArrayContent(mimeType, content))
            .setFields("id")
            .execute()
            .id
}

/**
 * Lists the live (not trashed) files that sit directly in the folder [folderId], newest first.
 */
fun Drive.listBackupFiles(folderId: String): FileList {
    return files().list()
            .setSpaces("drive")
            .setQ("'$folderId' in parents and mimeType != '$DRIVE_FOLDER_MIME_TYPE' and trashed = false")
            .setOrderBy("createdTime desc")
            .setFields("files(id,name,createdTime)")
            .setPageSize(100)
            .execute()
}

/**
 * Downloads the content of the file identified by [fileId].
 */
fun Drive.readFile(fileId: String): ByteArray {
    return files().get(fileId).executeMediaAsInputStream().use { it.readBytes() }
}

/**
 * Lists the id and name of every live file that sits directly in the folder [folderId], following all pages.
 */
fun Drive.listAllFileNames(folderId: String): List<File> {
    val result = mutableListOf<File>()
    var pageToken: String? = null
    do {
        val page = files().list()
                .setSpaces("drive")
                .setQ("'$folderId' in parents and mimeType != '$DRIVE_FOLDER_MIME_TYPE' and trashed = false")
                .setFields("nextPageToken,files(id,name)")
                .setPageSize(200)
                .setPageToken(pageToken)
                .execute()
        page.files?.let { result.addAll(it) }
        pageToken = page.nextPageToken
    } while (pageToken != null)
    return result
}

/**
 * Permanently deletes the file [fileId]; the app can only reach files it has created itself.
 */
fun Drive.deleteFile(fileId: String) {
    files().delete(fileId).execute()
}
