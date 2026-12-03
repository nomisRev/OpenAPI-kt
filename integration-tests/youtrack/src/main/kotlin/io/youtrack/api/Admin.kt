package io.youtrack.api

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.ResponseException
import io.ktor.client.plugins.contentnegotiation.exclude
import io.ktor.client.request.`get`
import io.ktor.client.request.`header`
import io.ktor.client.request.delete
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.http.encodeURLParameter
import io.youtrack.model.AppearanceSettingsRead
import io.youtrack.model.AppearanceSettingsWrite
import io.youtrack.model.BackupFile
import io.youtrack.model.BaseArticleRead
import io.youtrack.model.BundleElementRead
import io.youtrack.model.BundleElementWrite
import io.youtrack.model.BundleRead
import io.youtrack.model.BundleWrite
import io.youtrack.model.CustomFieldDefaultsRead
import io.youtrack.model.CustomFieldDefaultsWrite
import io.youtrack.model.CustomFieldRead
import io.youtrack.model.CustomFieldWrite
import io.youtrack.model.DatabaseBackupSettingsRead
import io.youtrack.model.DatabaseBackupSettingsWrite
import io.youtrack.model.FieldTypeRead
import io.youtrack.model.GlobalSettingsRead
import io.youtrack.model.GlobalSettingsWrite
import io.youtrack.model.GlobalTimeTrackingSettings
import io.youtrack.model.IssueFolderRead
import io.youtrack.model.IssueFolderWrite
import io.youtrack.model.IssueRead
import io.youtrack.model.IssueWrite
import io.youtrack.model.LicenseRead
import io.youtrack.model.LicenseWrite
import io.youtrack.model.LocaleSettingsRead
import io.youtrack.model.LocaleSettingsWrite
import io.youtrack.model.NotificationSettingsRead
import io.youtrack.model.NotificationSettingsWrite
import io.youtrack.model.ProjectCustomFieldRead
import io.youtrack.model.ProjectCustomFieldWrite
import io.youtrack.model.ProjectTimeTrackingSettingsRead
import io.youtrack.model.ProjectTimeTrackingSettingsWrite
import io.youtrack.model.RestCorsSettingsRead
import io.youtrack.model.RestCorsSettingsWrite
import io.youtrack.model.SystemSettingsRead
import io.youtrack.model.SystemSettingsWrite
import io.youtrack.model.UserGroupRead
import io.youtrack.model.UserGroupWrite
import io.youtrack.model.UserRead
import io.youtrack.model.UserWrite
import io.youtrack.model.WorkItemTypeRead
import io.youtrack.model.WorkItemTypeWrite
import io.youtrack.model.WorkTimeSettingsRead
import io.youtrack.model.WorkTimeSettingsWrite
import kotlin.Boolean
import kotlin.Int
import kotlin.String
import kotlin.collections.List

public class Admin internal constructor(
  private val __client: HttpClient,
) {
  public val customFieldSettings: CustomFieldSettings = CustomFieldSettings(__client)

  public val databaseBackup: DatabaseBackup = DatabaseBackup(__client)

  public val globalSettings: GlobalSettings = GlobalSettings(__client)

  public val projects: Projects = Projects(__client)

  public val telemetry: Telemetry = Telemetry(__client)

  public val timeTrackingSettings: TimeTrackingSettings = TimeTrackingSettings(__client)

  public class CustomFieldSettings internal constructor(
    private val __client: HttpClient,
  ) {
    public val bundles: Bundles = Bundles(__client)

    public val customFields: CustomFields = CustomFields(__client)

    public val types: Types = Types(__client)

    public class Bundles internal constructor(
      private val __client: HttpClient,
    ) {
      public val build: Build = Build(__client)

      public val `enum`: Enum = Enum(__client)

      public val ownedField: OwnedField = OwnedField(__client)

      public val state: State = State(__client)

      public val user: User = User(__client)

      public val version: Version = Version(__client)

      public class Build internal constructor(
        private val __client: HttpClient,
      ) {
        public val `get`: Get = Get(__client)

        public val post: Post = Post(__client)

        public fun id(id: String): IdPath = IdPath(__client, id)

        public class Get internal constructor(
          private val __client: HttpClient,
        ) {
          public suspend operator fun invoke(
            fields: String? = null,
            skip: Int? = null,
            top: Int? = null,
          ): List<BundleRead.BuildBundle> {
            val response = __client.get("admin/customFieldSettings/bundles/build") {
              this.exclude(ContentType.Any)
              `header`(HttpHeaders.Accept, ContentType.Application.Json)
              if (fields != null) {
                this.url.encodedParameters.append("fields", fields.encodeURLParameter())
              }
              if (skip != null) {
                this.url.encodedParameters.append("%24skip", skip.toString())
              }
              if (top != null) {
                this.url.encodedParameters.append("%24top", top.toString())
              }
            }
            if (response.status.value != 200) throw ResponseException(response, "")
            return response.body()
          }
        }

        public class Post internal constructor(
          private val __client: HttpClient,
        ) {
          public suspend operator fun invoke(fields: String? = null, body: BundleWrite.BuildBundle? = null): BundleRead.BuildBundle {
            val response = __client.post("admin/customFieldSettings/bundles/build") {
              this.exclude(ContentType.Any)
              `header`(HttpHeaders.Accept, ContentType.Application.Json)
              if (fields != null) {
                this.url.encodedParameters.append("fields", fields.encodeURLParameter())
              }
              body?.let {
                contentType(ContentType.Application.Json)
                setBody(it)
              }
            }
            if (response.status.value != 200) throw ResponseException(response, "")
            return response.body()
          }
        }

        public class IdPath internal constructor(
          private val __client: HttpClient,
          private val _id: String,
        ) {
          public val delete: Delete = Delete(__client, _id)

          public val `get`: Get = Get(__client, _id)

          public val post: Post = Post(__client, _id)

          public val values: Values = Values(__client, _id)

          public class Delete internal constructor(
            private val __client: HttpClient,
            private val _id: String,
          ) {
            public suspend operator fun invoke() {
              val response = __client.delete("admin/customFieldSettings/bundles/build/${checkedPathSegment(this._id.encodeURLParameter())}")
              if (response.status.value != 200) throw ResponseException(response, "")
            }
          }

          public class Get internal constructor(
            private val __client: HttpClient,
            private val _id: String,
          ) {
            public suspend operator fun invoke(fields: String? = null): BundleRead.BuildBundle {
              val response = __client.get("admin/customFieldSettings/bundles/build/${checkedPathSegment(this._id.encodeURLParameter())}") {
                this.exclude(ContentType.Any)
                `header`(HttpHeaders.Accept, ContentType.Application.Json)
                if (fields != null) {
                  this.url.encodedParameters.append("fields", fields.encodeURLParameter())
                }
              }
              if (response.status.value != 200) throw ResponseException(response, "")
              return response.body()
            }
          }

          public class Post internal constructor(
            private val __client: HttpClient,
            private val _id: String,
          ) {
            public suspend operator fun invoke(fields: String? = null, body: BundleWrite.BuildBundle? = null): BundleRead.BuildBundle {
              val response = __client.post("admin/customFieldSettings/bundles/build/${checkedPathSegment(this._id.encodeURLParameter())}") {
                this.exclude(ContentType.Any)
                `header`(HttpHeaders.Accept, ContentType.Application.Json)
                if (fields != null) {
                  this.url.encodedParameters.append("fields", fields.encodeURLParameter())
                }
                body?.let {
                  contentType(ContentType.Application.Json)
                  setBody(it)
                }
              }
              if (response.status.value != 200) throw ResponseException(response, "")
              return response.body()
            }
          }

          public class Values internal constructor(
            private val __client: HttpClient,
            private val _id: String,
          ) {
            public val `get`: Get = Get(__client, _id)

            public val post: Post = Post(__client, _id)

            public fun buildBundleElementId(buildBundleElementId: String): BuildBundleElementIdPath = BuildBundleElementIdPath(__client, _id, buildBundleElementId)

            public class Get internal constructor(
              private val __client: HttpClient,
              private val _id: String,
            ) {
              public suspend operator fun invoke(
                fields: String? = null,
                skip: Int? = null,
                top: Int? = null,
              ): List<BundleElementRead.BuildBundleElement> {
                val response = __client.get("admin/customFieldSettings/bundles/build/${checkedPathSegment(this._id.encodeURLParameter())}/values") {
                  this.exclude(ContentType.Any)
                  `header`(HttpHeaders.Accept, ContentType.Application.Json)
                  if (fields != null) {
                    this.url.encodedParameters.append("fields", fields.encodeURLParameter())
                  }
                  if (skip != null) {
                    this.url.encodedParameters.append("%24skip", skip.toString())
                  }
                  if (top != null) {
                    this.url.encodedParameters.append("%24top", top.toString())
                  }
                }
                if (response.status.value != 200) throw ResponseException(response, "")
                return response.body()
              }
            }

            public class Post internal constructor(
              private val __client: HttpClient,
              private val _id: String,
            ) {
              public suspend operator fun invoke(fields: String? = null, body: BundleElementWrite.BuildBundleElement? = null): BundleElementRead.BuildBundleElement {
                val response = __client.post("admin/customFieldSettings/bundles/build/${checkedPathSegment(this._id.encodeURLParameter())}/values") {
                  this.exclude(ContentType.Any)
                  `header`(HttpHeaders.Accept, ContentType.Application.Json)
                  if (fields != null) {
                    this.url.encodedParameters.append("fields", fields.encodeURLParameter())
                  }
                  body?.let {
                    contentType(ContentType.Application.Json)
                    setBody(it)
                  }
                }
                if (response.status.value != 200) throw ResponseException(response, "")
                return response.body()
              }
            }

            public class BuildBundleElementIdPath internal constructor(
              private val __client: HttpClient,
              private val _id: String,
              private val _buildBundleElementId: String,
            ) {
              public val delete: Delete = Delete(__client, _id, _buildBundleElementId)

              public val `get`: Get = Get(__client, _id, _buildBundleElementId)

              public val post: Post = Post(__client, _id, _buildBundleElementId)

              public class Delete internal constructor(
                private val __client: HttpClient,
                private val _id: String,
                private val _buildBundleElementId: String,
              ) {
                public suspend operator fun invoke() {
                  val response = __client.delete("admin/customFieldSettings/bundles/build/${checkedPathSegment(this._id.encodeURLParameter())}/values/${checkedPathSegment(this._buildBundleElementId.encodeURLParameter())}")
                  if (response.status.value != 200) throw ResponseException(response, "")
                }
              }

              public class Get internal constructor(
                private val __client: HttpClient,
                private val _id: String,
                private val _buildBundleElementId: String,
              ) {
                public suspend operator fun invoke(fields: String? = null): BundleElementRead.BuildBundleElement {
                  val response = __client.get("admin/customFieldSettings/bundles/build/${checkedPathSegment(this._id.encodeURLParameter())}/values/${checkedPathSegment(this._buildBundleElementId.encodeURLParameter())}") {
                    this.exclude(ContentType.Any)
                    `header`(HttpHeaders.Accept, ContentType.Application.Json)
                    if (fields != null) {
                      this.url.encodedParameters.append("fields", fields.encodeURLParameter())
                    }
                  }
                  if (response.status.value != 200) throw ResponseException(response, "")
                  return response.body()
                }
              }

              public class Post internal constructor(
                private val __client: HttpClient,
                private val _id: String,
                private val _buildBundleElementId: String,
              ) {
                public suspend operator fun invoke(fields: String? = null, body: BundleElementWrite.BuildBundleElement? = null): BundleElementRead.BuildBundleElement {
                  val response = __client.post("admin/customFieldSettings/bundles/build/${checkedPathSegment(this._id.encodeURLParameter())}/values/${checkedPathSegment(this._buildBundleElementId.encodeURLParameter())}") {
                    this.exclude(ContentType.Any)
                    `header`(HttpHeaders.Accept, ContentType.Application.Json)
                    if (fields != null) {
                      this.url.encodedParameters.append("fields", fields.encodeURLParameter())
                    }
                    body?.let {
                      contentType(ContentType.Application.Json)
                      setBody(it)
                    }
                  }
                  if (response.status.value != 200) throw ResponseException(response, "")
                  return response.body()
                }
              }
            }
          }
        }
      }

      public class Enum internal constructor(
        private val __client: HttpClient,
      ) {
        public val `get`: Get = Get(__client)

        public val post: Post = Post(__client)

        public fun id(id: String): IdPath = IdPath(__client, id)

        public class Get internal constructor(
          private val __client: HttpClient,
        ) {
          public suspend operator fun invoke(
            fields: String? = null,
            skip: Int? = null,
            top: Int? = null,
          ): List<BundleRead.EnumBundle> {
            val response = __client.get("admin/customFieldSettings/bundles/enum") {
              this.exclude(ContentType.Any)
              `header`(HttpHeaders.Accept, ContentType.Application.Json)
              if (fields != null) {
                this.url.encodedParameters.append("fields", fields.encodeURLParameter())
              }
              if (skip != null) {
                this.url.encodedParameters.append("%24skip", skip.toString())
              }
              if (top != null) {
                this.url.encodedParameters.append("%24top", top.toString())
              }
            }
            if (response.status.value != 200) throw ResponseException(response, "")
            return response.body()
          }
        }

        public class Post internal constructor(
          private val __client: HttpClient,
        ) {
          public suspend operator fun invoke(fields: String? = null, body: BundleWrite.EnumBundle? = null): BundleRead.EnumBundle {
            val response = __client.post("admin/customFieldSettings/bundles/enum") {
              this.exclude(ContentType.Any)
              `header`(HttpHeaders.Accept, ContentType.Application.Json)
              if (fields != null) {
                this.url.encodedParameters.append("fields", fields.encodeURLParameter())
              }
              body?.let {
                contentType(ContentType.Application.Json)
                setBody(it)
              }
            }
            if (response.status.value != 200) throw ResponseException(response, "")
            return response.body()
          }
        }

        public class IdPath internal constructor(
          private val __client: HttpClient,
          private val _id: String,
        ) {
          public val delete: Delete = Delete(__client, _id)

          public val `get`: Get = Get(__client, _id)

          public val post: Post = Post(__client, _id)

          public val values: Values = Values(__client, _id)

          public class Delete internal constructor(
            private val __client: HttpClient,
            private val _id: String,
          ) {
            public suspend operator fun invoke() {
              val response = __client.delete("admin/customFieldSettings/bundles/enum/${checkedPathSegment(this._id.encodeURLParameter())}")
              if (response.status.value != 200) throw ResponseException(response, "")
            }
          }

          public class Get internal constructor(
            private val __client: HttpClient,
            private val _id: String,
          ) {
            public suspend operator fun invoke(fields: String? = null): BundleRead.EnumBundle {
              val response = __client.get("admin/customFieldSettings/bundles/enum/${checkedPathSegment(this._id.encodeURLParameter())}") {
                this.exclude(ContentType.Any)
                `header`(HttpHeaders.Accept, ContentType.Application.Json)
                if (fields != null) {
                  this.url.encodedParameters.append("fields", fields.encodeURLParameter())
                }
              }
              if (response.status.value != 200) throw ResponseException(response, "")
              return response.body()
            }
          }

          public class Post internal constructor(
            private val __client: HttpClient,
            private val _id: String,
          ) {
            public suspend operator fun invoke(fields: String? = null, body: BundleWrite.EnumBundle? = null): BundleRead.EnumBundle {
              val response = __client.post("admin/customFieldSettings/bundles/enum/${checkedPathSegment(this._id.encodeURLParameter())}") {
                this.exclude(ContentType.Any)
                `header`(HttpHeaders.Accept, ContentType.Application.Json)
                if (fields != null) {
                  this.url.encodedParameters.append("fields", fields.encodeURLParameter())
                }
                body?.let {
                  contentType(ContentType.Application.Json)
                  setBody(it)
                }
              }
              if (response.status.value != 200) throw ResponseException(response, "")
              return response.body()
            }
          }

          public class Values internal constructor(
            private val __client: HttpClient,
            private val _id: String,
          ) {
            public val `get`: Get = Get(__client, _id)

            public val post: Post = Post(__client, _id)

            public fun enumBundleElementId(enumBundleElementId: String): EnumBundleElementIdPath = EnumBundleElementIdPath(__client, _id, enumBundleElementId)

            public class Get internal constructor(
              private val __client: HttpClient,
              private val _id: String,
            ) {
              public suspend operator fun invoke(
                fields: String? = null,
                skip: Int? = null,
                top: Int? = null,
              ): List<BundleElementRead.EnumBundleElement> {
                val response = __client.get("admin/customFieldSettings/bundles/enum/${checkedPathSegment(this._id.encodeURLParameter())}/values") {
                  this.exclude(ContentType.Any)
                  `header`(HttpHeaders.Accept, ContentType.Application.Json)
                  if (fields != null) {
                    this.url.encodedParameters.append("fields", fields.encodeURLParameter())
                  }
                  if (skip != null) {
                    this.url.encodedParameters.append("%24skip", skip.toString())
                  }
                  if (top != null) {
                    this.url.encodedParameters.append("%24top", top.toString())
                  }
                }
                if (response.status.value != 200) throw ResponseException(response, "")
                return response.body()
              }
            }

            public class Post internal constructor(
              private val __client: HttpClient,
              private val _id: String,
            ) {
              public suspend operator fun invoke(fields: String? = null, body: BundleElementWrite.EnumBundleElement? = null): BundleElementRead.EnumBundleElement {
                val response = __client.post("admin/customFieldSettings/bundles/enum/${checkedPathSegment(this._id.encodeURLParameter())}/values") {
                  this.exclude(ContentType.Any)
                  `header`(HttpHeaders.Accept, ContentType.Application.Json)
                  if (fields != null) {
                    this.url.encodedParameters.append("fields", fields.encodeURLParameter())
                  }
                  body?.let {
                    contentType(ContentType.Application.Json)
                    setBody(it)
                  }
                }
                if (response.status.value != 200) throw ResponseException(response, "")
                return response.body()
              }
            }

            public class EnumBundleElementIdPath internal constructor(
              private val __client: HttpClient,
              private val _id: String,
              private val _enumBundleElementId: String,
            ) {
              public val delete: Delete = Delete(__client, _id, _enumBundleElementId)

              public val `get`: Get = Get(__client, _id, _enumBundleElementId)

              public val post: Post = Post(__client, _id, _enumBundleElementId)

              public class Delete internal constructor(
                private val __client: HttpClient,
                private val _id: String,
                private val _enumBundleElementId: String,
              ) {
                public suspend operator fun invoke() {
                  val response = __client.delete("admin/customFieldSettings/bundles/enum/${checkedPathSegment(this._id.encodeURLParameter())}/values/${checkedPathSegment(this._enumBundleElementId.encodeURLParameter())}")
                  if (response.status.value != 200) throw ResponseException(response, "")
                }
              }

              public class Get internal constructor(
                private val __client: HttpClient,
                private val _id: String,
                private val _enumBundleElementId: String,
              ) {
                public suspend operator fun invoke(fields: String? = null): BundleElementRead.EnumBundleElement {
                  val response = __client.get("admin/customFieldSettings/bundles/enum/${checkedPathSegment(this._id.encodeURLParameter())}/values/${checkedPathSegment(this._enumBundleElementId.encodeURLParameter())}") {
                    this.exclude(ContentType.Any)
                    `header`(HttpHeaders.Accept, ContentType.Application.Json)
                    if (fields != null) {
                      this.url.encodedParameters.append("fields", fields.encodeURLParameter())
                    }
                  }
                  if (response.status.value != 200) throw ResponseException(response, "")
                  return response.body()
                }
              }

              public class Post internal constructor(
                private val __client: HttpClient,
                private val _id: String,
                private val _enumBundleElementId: String,
              ) {
                public suspend operator fun invoke(fields: String? = null, body: BundleElementWrite.EnumBundleElement? = null): BundleElementRead.EnumBundleElement {
                  val response = __client.post("admin/customFieldSettings/bundles/enum/${checkedPathSegment(this._id.encodeURLParameter())}/values/${checkedPathSegment(this._enumBundleElementId.encodeURLParameter())}") {
                    this.exclude(ContentType.Any)
                    `header`(HttpHeaders.Accept, ContentType.Application.Json)
                    if (fields != null) {
                      this.url.encodedParameters.append("fields", fields.encodeURLParameter())
                    }
                    body?.let {
                      contentType(ContentType.Application.Json)
                      setBody(it)
                    }
                  }
                  if (response.status.value != 200) throw ResponseException(response, "")
                  return response.body()
                }
              }
            }
          }
        }
      }

      public class OwnedField internal constructor(
        private val __client: HttpClient,
      ) {
        public val `get`: Get = Get(__client)

        public val post: Post = Post(__client)

        public fun id(id: String): IdPath = IdPath(__client, id)

        public class Get internal constructor(
          private val __client: HttpClient,
        ) {
          public suspend operator fun invoke(
            fields: String? = null,
            skip: Int? = null,
            top: Int? = null,
          ): List<BundleRead.OwnedBundle> {
            val response = __client.get("admin/customFieldSettings/bundles/ownedField") {
              this.exclude(ContentType.Any)
              `header`(HttpHeaders.Accept, ContentType.Application.Json)
              if (fields != null) {
                this.url.encodedParameters.append("fields", fields.encodeURLParameter())
              }
              if (skip != null) {
                this.url.encodedParameters.append("%24skip", skip.toString())
              }
              if (top != null) {
                this.url.encodedParameters.append("%24top", top.toString())
              }
            }
            if (response.status.value != 200) throw ResponseException(response, "")
            return response.body()
          }
        }

        public class Post internal constructor(
          private val __client: HttpClient,
        ) {
          public suspend operator fun invoke(fields: String? = null, body: BundleWrite.OwnedBundle? = null): BundleRead.OwnedBundle {
            val response = __client.post("admin/customFieldSettings/bundles/ownedField") {
              this.exclude(ContentType.Any)
              `header`(HttpHeaders.Accept, ContentType.Application.Json)
              if (fields != null) {
                this.url.encodedParameters.append("fields", fields.encodeURLParameter())
              }
              body?.let {
                contentType(ContentType.Application.Json)
                setBody(it)
              }
            }
            if (response.status.value != 200) throw ResponseException(response, "")
            return response.body()
          }
        }

        public class IdPath internal constructor(
          private val __client: HttpClient,
          private val _id: String,
        ) {
          public val delete: Delete = Delete(__client, _id)

          public val `get`: Get = Get(__client, _id)

          public val post: Post = Post(__client, _id)

          public val values: Values = Values(__client, _id)

          public class Delete internal constructor(
            private val __client: HttpClient,
            private val _id: String,
          ) {
            public suspend operator fun invoke() {
              val response = __client.delete("admin/customFieldSettings/bundles/ownedField/${checkedPathSegment(this._id.encodeURLParameter())}")
              if (response.status.value != 200) throw ResponseException(response, "")
            }
          }

          public class Get internal constructor(
            private val __client: HttpClient,
            private val _id: String,
          ) {
            public suspend operator fun invoke(fields: String? = null): BundleRead.OwnedBundle {
              val response = __client.get("admin/customFieldSettings/bundles/ownedField/${checkedPathSegment(this._id.encodeURLParameter())}") {
                this.exclude(ContentType.Any)
                `header`(HttpHeaders.Accept, ContentType.Application.Json)
                if (fields != null) {
                  this.url.encodedParameters.append("fields", fields.encodeURLParameter())
                }
              }
              if (response.status.value != 200) throw ResponseException(response, "")
              return response.body()
            }
          }

          public class Post internal constructor(
            private val __client: HttpClient,
            private val _id: String,
          ) {
            public suspend operator fun invoke(fields: String? = null, body: BundleWrite.OwnedBundle? = null): BundleRead.OwnedBundle {
              val response = __client.post("admin/customFieldSettings/bundles/ownedField/${checkedPathSegment(this._id.encodeURLParameter())}") {
                this.exclude(ContentType.Any)
                `header`(HttpHeaders.Accept, ContentType.Application.Json)
                if (fields != null) {
                  this.url.encodedParameters.append("fields", fields.encodeURLParameter())
                }
                body?.let {
                  contentType(ContentType.Application.Json)
                  setBody(it)
                }
              }
              if (response.status.value != 200) throw ResponseException(response, "")
              return response.body()
            }
          }

          public class Values internal constructor(
            private val __client: HttpClient,
            private val _id: String,
          ) {
            public val `get`: Get = Get(__client, _id)

            public val post: Post = Post(__client, _id)

            public fun ownedBundleElementId(ownedBundleElementId: String): OwnedBundleElementIdPath = OwnedBundleElementIdPath(__client, _id, ownedBundleElementId)

            public class Get internal constructor(
              private val __client: HttpClient,
              private val _id: String,
            ) {
              public suspend operator fun invoke(
                fields: String? = null,
                skip: Int? = null,
                top: Int? = null,
              ): List<BundleElementRead.OwnedBundleElement> {
                val response = __client.get("admin/customFieldSettings/bundles/ownedField/${checkedPathSegment(this._id.encodeURLParameter())}/values") {
                  this.exclude(ContentType.Any)
                  `header`(HttpHeaders.Accept, ContentType.Application.Json)
                  if (fields != null) {
                    this.url.encodedParameters.append("fields", fields.encodeURLParameter())
                  }
                  if (skip != null) {
                    this.url.encodedParameters.append("%24skip", skip.toString())
                  }
                  if (top != null) {
                    this.url.encodedParameters.append("%24top", top.toString())
                  }
                }
                if (response.status.value != 200) throw ResponseException(response, "")
                return response.body()
              }
            }

            public class Post internal constructor(
              private val __client: HttpClient,
              private val _id: String,
            ) {
              public suspend operator fun invoke(fields: String? = null, body: BundleElementWrite.OwnedBundleElement? = null): BundleElementRead.OwnedBundleElement {
                val response = __client.post("admin/customFieldSettings/bundles/ownedField/${checkedPathSegment(this._id.encodeURLParameter())}/values") {
                  this.exclude(ContentType.Any)
                  `header`(HttpHeaders.Accept, ContentType.Application.Json)
                  if (fields != null) {
                    this.url.encodedParameters.append("fields", fields.encodeURLParameter())
                  }
                  body?.let {
                    contentType(ContentType.Application.Json)
                    setBody(it)
                  }
                }
                if (response.status.value != 200) throw ResponseException(response, "")
                return response.body()
              }
            }

            public class OwnedBundleElementIdPath internal constructor(
              private val __client: HttpClient,
              private val _id: String,
              private val _ownedBundleElementId: String,
            ) {
              public val delete: Delete = Delete(__client, _id, _ownedBundleElementId)

              public val `get`: Get = Get(__client, _id, _ownedBundleElementId)

              public val post: Post = Post(__client, _id, _ownedBundleElementId)

              public class Delete internal constructor(
                private val __client: HttpClient,
                private val _id: String,
                private val _ownedBundleElementId: String,
              ) {
                public suspend operator fun invoke() {
                  val response = __client.delete("admin/customFieldSettings/bundles/ownedField/${checkedPathSegment(this._id.encodeURLParameter())}/values/${checkedPathSegment(this._ownedBundleElementId.encodeURLParameter())}")
                  if (response.status.value != 200) throw ResponseException(response, "")
                }
              }

              public class Get internal constructor(
                private val __client: HttpClient,
                private val _id: String,
                private val _ownedBundleElementId: String,
              ) {
                public suspend operator fun invoke(fields: String? = null): BundleElementRead.OwnedBundleElement {
                  val response = __client.get("admin/customFieldSettings/bundles/ownedField/${checkedPathSegment(this._id.encodeURLParameter())}/values/${checkedPathSegment(this._ownedBundleElementId.encodeURLParameter())}") {
                    this.exclude(ContentType.Any)
                    `header`(HttpHeaders.Accept, ContentType.Application.Json)
                    if (fields != null) {
                      this.url.encodedParameters.append("fields", fields.encodeURLParameter())
                    }
                  }
                  if (response.status.value != 200) throw ResponseException(response, "")
                  return response.body()
                }
              }

              public class Post internal constructor(
                private val __client: HttpClient,
                private val _id: String,
                private val _ownedBundleElementId: String,
              ) {
                public suspend operator fun invoke(fields: String? = null, body: BundleElementWrite.OwnedBundleElement? = null): BundleElementRead.OwnedBundleElement {
                  val response = __client.post("admin/customFieldSettings/bundles/ownedField/${checkedPathSegment(this._id.encodeURLParameter())}/values/${checkedPathSegment(this._ownedBundleElementId.encodeURLParameter())}") {
                    this.exclude(ContentType.Any)
                    `header`(HttpHeaders.Accept, ContentType.Application.Json)
                    if (fields != null) {
                      this.url.encodedParameters.append("fields", fields.encodeURLParameter())
                    }
                    body?.let {
                      contentType(ContentType.Application.Json)
                      setBody(it)
                    }
                  }
                  if (response.status.value != 200) throw ResponseException(response, "")
                  return response.body()
                }
              }
            }
          }
        }
      }

      public class State internal constructor(
        private val __client: HttpClient,
      ) {
        public val `get`: Get = Get(__client)

        public val post: Post = Post(__client)

        public fun id(id: String): IdPath = IdPath(__client, id)

        public class Get internal constructor(
          private val __client: HttpClient,
        ) {
          public suspend operator fun invoke(
            fields: String? = null,
            skip: Int? = null,
            top: Int? = null,
          ): List<BundleRead.StateBundle> {
            val response = __client.get("admin/customFieldSettings/bundles/state") {
              this.exclude(ContentType.Any)
              `header`(HttpHeaders.Accept, ContentType.Application.Json)
              if (fields != null) {
                this.url.encodedParameters.append("fields", fields.encodeURLParameter())
              }
              if (skip != null) {
                this.url.encodedParameters.append("%24skip", skip.toString())
              }
              if (top != null) {
                this.url.encodedParameters.append("%24top", top.toString())
              }
            }
            if (response.status.value != 200) throw ResponseException(response, "")
            return response.body()
          }
        }

        public class Post internal constructor(
          private val __client: HttpClient,
        ) {
          public suspend operator fun invoke(fields: String? = null, body: BundleWrite.StateBundle? = null): BundleRead.StateBundle {
            val response = __client.post("admin/customFieldSettings/bundles/state") {
              this.exclude(ContentType.Any)
              `header`(HttpHeaders.Accept, ContentType.Application.Json)
              if (fields != null) {
                this.url.encodedParameters.append("fields", fields.encodeURLParameter())
              }
              body?.let {
                contentType(ContentType.Application.Json)
                setBody(it)
              }
            }
            if (response.status.value != 200) throw ResponseException(response, "")
            return response.body()
          }
        }

        public class IdPath internal constructor(
          private val __client: HttpClient,
          private val _id: String,
        ) {
          public val delete: Delete = Delete(__client, _id)

          public val `get`: Get = Get(__client, _id)

          public val post: Post = Post(__client, _id)

          public val values: Values = Values(__client, _id)

          public class Delete internal constructor(
            private val __client: HttpClient,
            private val _id: String,
          ) {
            public suspend operator fun invoke() {
              val response = __client.delete("admin/customFieldSettings/bundles/state/${checkedPathSegment(this._id.encodeURLParameter())}")
              if (response.status.value != 200) throw ResponseException(response, "")
            }
          }

          public class Get internal constructor(
            private val __client: HttpClient,
            private val _id: String,
          ) {
            public suspend operator fun invoke(fields: String? = null): BundleRead.StateBundle {
              val response = __client.get("admin/customFieldSettings/bundles/state/${checkedPathSegment(this._id.encodeURLParameter())}") {
                this.exclude(ContentType.Any)
                `header`(HttpHeaders.Accept, ContentType.Application.Json)
                if (fields != null) {
                  this.url.encodedParameters.append("fields", fields.encodeURLParameter())
                }
              }
              if (response.status.value != 200) throw ResponseException(response, "")
              return response.body()
            }
          }

          public class Post internal constructor(
            private val __client: HttpClient,
            private val _id: String,
          ) {
            public suspend operator fun invoke(fields: String? = null, body: BundleWrite.StateBundle? = null): BundleRead.StateBundle {
              val response = __client.post("admin/customFieldSettings/bundles/state/${checkedPathSegment(this._id.encodeURLParameter())}") {
                this.exclude(ContentType.Any)
                `header`(HttpHeaders.Accept, ContentType.Application.Json)
                if (fields != null) {
                  this.url.encodedParameters.append("fields", fields.encodeURLParameter())
                }
                body?.let {
                  contentType(ContentType.Application.Json)
                  setBody(it)
                }
              }
              if (response.status.value != 200) throw ResponseException(response, "")
              return response.body()
            }
          }

          public class Values internal constructor(
            private val __client: HttpClient,
            private val _id: String,
          ) {
            public val `get`: Get = Get(__client, _id)

            public val post: Post = Post(__client, _id)

            public fun stateBundleElementId(stateBundleElementId: String): StateBundleElementIdPath = StateBundleElementIdPath(__client, _id, stateBundleElementId)

            public class Get internal constructor(
              private val __client: HttpClient,
              private val _id: String,
            ) {
              public suspend operator fun invoke(
                fields: String? = null,
                skip: Int? = null,
                top: Int? = null,
              ): List<BundleElementRead.StateBundleElement> {
                val response = __client.get("admin/customFieldSettings/bundles/state/${checkedPathSegment(this._id.encodeURLParameter())}/values") {
                  this.exclude(ContentType.Any)
                  `header`(HttpHeaders.Accept, ContentType.Application.Json)
                  if (fields != null) {
                    this.url.encodedParameters.append("fields", fields.encodeURLParameter())
                  }
                  if (skip != null) {
                    this.url.encodedParameters.append("%24skip", skip.toString())
                  }
                  if (top != null) {
                    this.url.encodedParameters.append("%24top", top.toString())
                  }
                }
                if (response.status.value != 200) throw ResponseException(response, "")
                return response.body()
              }
            }

            public class Post internal constructor(
              private val __client: HttpClient,
              private val _id: String,
            ) {
              public suspend operator fun invoke(fields: String? = null, body: BundleElementWrite.StateBundleElement? = null): BundleElementRead.StateBundleElement {
                val response = __client.post("admin/customFieldSettings/bundles/state/${checkedPathSegment(this._id.encodeURLParameter())}/values") {
                  this.exclude(ContentType.Any)
                  `header`(HttpHeaders.Accept, ContentType.Application.Json)
                  if (fields != null) {
                    this.url.encodedParameters.append("fields", fields.encodeURLParameter())
                  }
                  body?.let {
                    contentType(ContentType.Application.Json)
                    setBody(it)
                  }
                }
                if (response.status.value != 200) throw ResponseException(response, "")
                return response.body()
              }
            }

            public class StateBundleElementIdPath internal constructor(
              private val __client: HttpClient,
              private val _id: String,
              private val _stateBundleElementId: String,
            ) {
              public val delete: Delete = Delete(__client, _id, _stateBundleElementId)

              public val `get`: Get = Get(__client, _id, _stateBundleElementId)

              public val post: Post = Post(__client, _id, _stateBundleElementId)

              public class Delete internal constructor(
                private val __client: HttpClient,
                private val _id: String,
                private val _stateBundleElementId: String,
              ) {
                public suspend operator fun invoke() {
                  val response = __client.delete("admin/customFieldSettings/bundles/state/${checkedPathSegment(this._id.encodeURLParameter())}/values/${checkedPathSegment(this._stateBundleElementId.encodeURLParameter())}")
                  if (response.status.value != 200) throw ResponseException(response, "")
                }
              }

              public class Get internal constructor(
                private val __client: HttpClient,
                private val _id: String,
                private val _stateBundleElementId: String,
              ) {
                public suspend operator fun invoke(fields: String? = null): BundleElementRead.StateBundleElement {
                  val response = __client.get("admin/customFieldSettings/bundles/state/${checkedPathSegment(this._id.encodeURLParameter())}/values/${checkedPathSegment(this._stateBundleElementId.encodeURLParameter())}") {
                    this.exclude(ContentType.Any)
                    `header`(HttpHeaders.Accept, ContentType.Application.Json)
                    if (fields != null) {
                      this.url.encodedParameters.append("fields", fields.encodeURLParameter())
                    }
                  }
                  if (response.status.value != 200) throw ResponseException(response, "")
                  return response.body()
                }
              }

              public class Post internal constructor(
                private val __client: HttpClient,
                private val _id: String,
                private val _stateBundleElementId: String,
              ) {
                public suspend operator fun invoke(fields: String? = null, body: BundleElementWrite.StateBundleElement? = null): BundleElementRead.StateBundleElement {
                  val response = __client.post("admin/customFieldSettings/bundles/state/${checkedPathSegment(this._id.encodeURLParameter())}/values/${checkedPathSegment(this._stateBundleElementId.encodeURLParameter())}") {
                    this.exclude(ContentType.Any)
                    `header`(HttpHeaders.Accept, ContentType.Application.Json)
                    if (fields != null) {
                      this.url.encodedParameters.append("fields", fields.encodeURLParameter())
                    }
                    body?.let {
                      contentType(ContentType.Application.Json)
                      setBody(it)
                    }
                  }
                  if (response.status.value != 200) throw ResponseException(response, "")
                  return response.body()
                }
              }
            }
          }
        }
      }

      public class User internal constructor(
        private val __client: HttpClient,
      ) {
        public val `get`: Get = Get(__client)

        public val post: Post = Post(__client)

        public fun id(id: String): IdPath = IdPath(__client, id)

        public class Get internal constructor(
          private val __client: HttpClient,
        ) {
          public suspend operator fun invoke(
            fields: String? = null,
            skip: Int? = null,
            top: Int? = null,
          ): List<BundleRead.UserBundle> {
            val response = __client.get("admin/customFieldSettings/bundles/user") {
              this.exclude(ContentType.Any)
              `header`(HttpHeaders.Accept, ContentType.Application.Json)
              if (fields != null) {
                this.url.encodedParameters.append("fields", fields.encodeURLParameter())
              }
              if (skip != null) {
                this.url.encodedParameters.append("%24skip", skip.toString())
              }
              if (top != null) {
                this.url.encodedParameters.append("%24top", top.toString())
              }
            }
            if (response.status.value != 200) throw ResponseException(response, "")
            return response.body()
          }
        }

        public class Post internal constructor(
          private val __client: HttpClient,
        ) {
          public suspend operator fun invoke(fields: String? = null, body: BundleWrite.UserBundle? = null): BundleRead.UserBundle {
            val response = __client.post("admin/customFieldSettings/bundles/user") {
              this.exclude(ContentType.Any)
              `header`(HttpHeaders.Accept, ContentType.Application.Json)
              if (fields != null) {
                this.url.encodedParameters.append("fields", fields.encodeURLParameter())
              }
              body?.let {
                contentType(ContentType.Application.Json)
                setBody(it)
              }
            }
            if (response.status.value != 200) throw ResponseException(response, "")
            return response.body()
          }
        }

        public class IdPath internal constructor(
          private val __client: HttpClient,
          private val _id: String,
        ) {
          public val delete: Delete = Delete(__client, _id)

          public val `get`: Get = Get(__client, _id)

          public val post: Post = Post(__client, _id)

          public val aggregatedUsers: AggregatedUsers = AggregatedUsers(__client, _id)

          public val groups: Groups = Groups(__client, _id)

          public val individuals: Individuals = Individuals(__client, _id)

          public class Delete internal constructor(
            private val __client: HttpClient,
            private val _id: String,
          ) {
            public suspend operator fun invoke() {
              val response = __client.delete("admin/customFieldSettings/bundles/user/${checkedPathSegment(this._id.encodeURLParameter())}")
              if (response.status.value != 200) throw ResponseException(response, "")
            }
          }

          public class Get internal constructor(
            private val __client: HttpClient,
            private val _id: String,
          ) {
            public suspend operator fun invoke(fields: String? = null): BundleRead.UserBundle {
              val response = __client.get("admin/customFieldSettings/bundles/user/${checkedPathSegment(this._id.encodeURLParameter())}") {
                this.exclude(ContentType.Any)
                `header`(HttpHeaders.Accept, ContentType.Application.Json)
                if (fields != null) {
                  this.url.encodedParameters.append("fields", fields.encodeURLParameter())
                }
              }
              if (response.status.value != 200) throw ResponseException(response, "")
              return response.body()
            }
          }

          public class Post internal constructor(
            private val __client: HttpClient,
            private val _id: String,
          ) {
            public suspend operator fun invoke(fields: String? = null, body: BundleWrite.UserBundle? = null): BundleRead.UserBundle {
              val response = __client.post("admin/customFieldSettings/bundles/user/${checkedPathSegment(this._id.encodeURLParameter())}") {
                this.exclude(ContentType.Any)
                `header`(HttpHeaders.Accept, ContentType.Application.Json)
                if (fields != null) {
                  this.url.encodedParameters.append("fields", fields.encodeURLParameter())
                }
                body?.let {
                  contentType(ContentType.Application.Json)
                  setBody(it)
                }
              }
              if (response.status.value != 200) throw ResponseException(response, "")
              return response.body()
            }
          }

          public class AggregatedUsers internal constructor(
            private val __client: HttpClient,
            private val _id: String,
          ) {
            public val `get`: Get = Get(__client, _id)

            public class Get internal constructor(
              private val __client: HttpClient,
              private val _id: String,
            ) {
              public suspend operator fun invoke(
                fields: String? = null,
                skip: Int? = null,
                top: Int? = null,
              ): List<UserRead> {
                val response = __client.get("admin/customFieldSettings/bundles/user/${checkedPathSegment(this._id.encodeURLParameter())}/aggregatedUsers") {
                  this.exclude(ContentType.Any)
                  `header`(HttpHeaders.Accept, ContentType.Application.Json)
                  if (fields != null) {
                    this.url.encodedParameters.append("fields", fields.encodeURLParameter())
                  }
                  if (skip != null) {
                    this.url.encodedParameters.append("%24skip", skip.toString())
                  }
                  if (top != null) {
                    this.url.encodedParameters.append("%24top", top.toString())
                  }
                }
                if (response.status.value != 200) throw ResponseException(response, "")
                return response.body()
              }
            }
          }

          public class Groups internal constructor(
            private val __client: HttpClient,
            private val _id: String,
          ) {
            public val `get`: Get = Get(__client, _id)

            public val post: Post = Post(__client, _id)

            public fun userGroupId(userGroupId: String): UserGroupIdPath = UserGroupIdPath(__client, _id, userGroupId)

            public class Get internal constructor(
              private val __client: HttpClient,
              private val _id: String,
            ) {
              public suspend operator fun invoke(
                fields: String? = null,
                skip: Int? = null,
                top: Int? = null,
              ): List<UserGroupRead> {
                val response = __client.get("admin/customFieldSettings/bundles/user/${checkedPathSegment(this._id.encodeURLParameter())}/groups") {
                  this.exclude(ContentType.Any)
                  `header`(HttpHeaders.Accept, ContentType.Application.Json)
                  if (fields != null) {
                    this.url.encodedParameters.append("fields", fields.encodeURLParameter())
                  }
                  if (skip != null) {
                    this.url.encodedParameters.append("%24skip", skip.toString())
                  }
                  if (top != null) {
                    this.url.encodedParameters.append("%24top", top.toString())
                  }
                }
                if (response.status.value != 200) throw ResponseException(response, "")
                return response.body()
              }
            }

            public class Post internal constructor(
              private val __client: HttpClient,
              private val _id: String,
            ) {
              public suspend operator fun invoke(fields: String? = null, body: UserGroupWrite? = null): UserGroupRead {
                val response = __client.post("admin/customFieldSettings/bundles/user/${checkedPathSegment(this._id.encodeURLParameter())}/groups") {
                  this.exclude(ContentType.Any)
                  `header`(HttpHeaders.Accept, ContentType.Application.Json)
                  if (fields != null) {
                    this.url.encodedParameters.append("fields", fields.encodeURLParameter())
                  }
                  body?.let {
                    contentType(ContentType.Application.Json)
                    setBody(it)
                  }
                }
                if (response.status.value != 200) throw ResponseException(response, "")
                return response.body()
              }
            }

            public class UserGroupIdPath internal constructor(
              private val __client: HttpClient,
              private val _id: String,
              private val _userGroupId: String,
            ) {
              public val delete: Delete = Delete(__client, _id, _userGroupId)

              public val `get`: Get = Get(__client, _id, _userGroupId)

              public class Delete internal constructor(
                private val __client: HttpClient,
                private val _id: String,
                private val _userGroupId: String,
              ) {
                public suspend operator fun invoke() {
                  val response = __client.delete("admin/customFieldSettings/bundles/user/${checkedPathSegment(this._id.encodeURLParameter())}/groups/${checkedPathSegment(this._userGroupId.encodeURLParameter())}")
                  if (response.status.value != 200) throw ResponseException(response, "")
                }
              }

              public class Get internal constructor(
                private val __client: HttpClient,
                private val _id: String,
                private val _userGroupId: String,
              ) {
                public suspend operator fun invoke(fields: String? = null): UserGroupRead {
                  val response = __client.get("admin/customFieldSettings/bundles/user/${checkedPathSegment(this._id.encodeURLParameter())}/groups/${checkedPathSegment(this._userGroupId.encodeURLParameter())}") {
                    this.exclude(ContentType.Any)
                    `header`(HttpHeaders.Accept, ContentType.Application.Json)
                    if (fields != null) {
                      this.url.encodedParameters.append("fields", fields.encodeURLParameter())
                    }
                  }
                  if (response.status.value != 200) throw ResponseException(response, "")
                  return response.body()
                }
              }
            }
          }

          public class Individuals internal constructor(
            private val __client: HttpClient,
            private val _id: String,
          ) {
            public val `get`: Get = Get(__client, _id)

            public val post: Post = Post(__client, _id)

            public fun userId(userId: String): UserIdPath = UserIdPath(__client, _id, userId)

            public class Get internal constructor(
              private val __client: HttpClient,
              private val _id: String,
            ) {
              public suspend operator fun invoke(
                fields: String? = null,
                skip: Int? = null,
                top: Int? = null,
              ): List<UserRead> {
                val response = __client.get("admin/customFieldSettings/bundles/user/${checkedPathSegment(this._id.encodeURLParameter())}/individuals") {
                  this.exclude(ContentType.Any)
                  `header`(HttpHeaders.Accept, ContentType.Application.Json)
                  if (fields != null) {
                    this.url.encodedParameters.append("fields", fields.encodeURLParameter())
                  }
                  if (skip != null) {
                    this.url.encodedParameters.append("%24skip", skip.toString())
                  }
                  if (top != null) {
                    this.url.encodedParameters.append("%24top", top.toString())
                  }
                }
                if (response.status.value != 200) throw ResponseException(response, "")
                return response.body()
              }
            }

            public class Post internal constructor(
              private val __client: HttpClient,
              private val _id: String,
            ) {
              public suspend operator fun invoke(fields: String? = null, body: UserWrite? = null): UserRead {
                val response = __client.post("admin/customFieldSettings/bundles/user/${checkedPathSegment(this._id.encodeURLParameter())}/individuals") {
                  this.exclude(ContentType.Any)
                  `header`(HttpHeaders.Accept, ContentType.Application.Json)
                  if (fields != null) {
                    this.url.encodedParameters.append("fields", fields.encodeURLParameter())
                  }
                  body?.let {
                    contentType(ContentType.Application.Json)
                    setBody(it)
                  }
                }
                if (response.status.value != 200) throw ResponseException(response, "")
                return response.body()
              }
            }

            public class UserIdPath internal constructor(
              private val __client: HttpClient,
              private val _id: String,
              private val _userId: String,
            ) {
              public val delete: Delete = Delete(__client, _id, _userId)

              public val `get`: Get = Get(__client, _id, _userId)

              public class Delete internal constructor(
                private val __client: HttpClient,
                private val _id: String,
                private val _userId: String,
              ) {
                public suspend operator fun invoke() {
                  val response = __client.delete("admin/customFieldSettings/bundles/user/${checkedPathSegment(this._id.encodeURLParameter())}/individuals/${checkedPathSegment(this._userId.encodeURLParameter())}")
                  if (response.status.value != 200) throw ResponseException(response, "")
                }
              }

              public class Get internal constructor(
                private val __client: HttpClient,
                private val _id: String,
                private val _userId: String,
              ) {
                public suspend operator fun invoke(fields: String? = null): UserRead {
                  val response = __client.get("admin/customFieldSettings/bundles/user/${checkedPathSegment(this._id.encodeURLParameter())}/individuals/${checkedPathSegment(this._userId.encodeURLParameter())}") {
                    this.exclude(ContentType.Any)
                    `header`(HttpHeaders.Accept, ContentType.Application.Json)
                    if (fields != null) {
                      this.url.encodedParameters.append("fields", fields.encodeURLParameter())
                    }
                  }
                  if (response.status.value != 200) throw ResponseException(response, "")
                  return response.body()
                }
              }
            }
          }
        }
      }

      public class Version internal constructor(
        private val __client: HttpClient,
      ) {
        public val `get`: Get = Get(__client)

        public val post: Post = Post(__client)

        public fun id(id: String): IdPath = IdPath(__client, id)

        public class Get internal constructor(
          private val __client: HttpClient,
        ) {
          public suspend operator fun invoke(
            fields: String? = null,
            skip: Int? = null,
            top: Int? = null,
          ): List<BundleRead.VersionBundle> {
            val response = __client.get("admin/customFieldSettings/bundles/version") {
              this.exclude(ContentType.Any)
              `header`(HttpHeaders.Accept, ContentType.Application.Json)
              if (fields != null) {
                this.url.encodedParameters.append("fields", fields.encodeURLParameter())
              }
              if (skip != null) {
                this.url.encodedParameters.append("%24skip", skip.toString())
              }
              if (top != null) {
                this.url.encodedParameters.append("%24top", top.toString())
              }
            }
            if (response.status.value != 200) throw ResponseException(response, "")
            return response.body()
          }
        }

        public class Post internal constructor(
          private val __client: HttpClient,
        ) {
          public suspend operator fun invoke(fields: String? = null, body: BundleWrite.VersionBundle? = null): BundleRead.VersionBundle {
            val response = __client.post("admin/customFieldSettings/bundles/version") {
              this.exclude(ContentType.Any)
              `header`(HttpHeaders.Accept, ContentType.Application.Json)
              if (fields != null) {
                this.url.encodedParameters.append("fields", fields.encodeURLParameter())
              }
              body?.let {
                contentType(ContentType.Application.Json)
                setBody(it)
              }
            }
            if (response.status.value != 200) throw ResponseException(response, "")
            return response.body()
          }
        }

        public class IdPath internal constructor(
          private val __client: HttpClient,
          private val _id: String,
        ) {
          public val delete: Delete = Delete(__client, _id)

          public val `get`: Get = Get(__client, _id)

          public val post: Post = Post(__client, _id)

          public val values: Values = Values(__client, _id)

          public class Delete internal constructor(
            private val __client: HttpClient,
            private val _id: String,
          ) {
            public suspend operator fun invoke() {
              val response = __client.delete("admin/customFieldSettings/bundles/version/${checkedPathSegment(this._id.encodeURLParameter())}")
              if (response.status.value != 200) throw ResponseException(response, "")
            }
          }

          public class Get internal constructor(
            private val __client: HttpClient,
            private val _id: String,
          ) {
            public suspend operator fun invoke(fields: String? = null): BundleRead.VersionBundle {
              val response = __client.get("admin/customFieldSettings/bundles/version/${checkedPathSegment(this._id.encodeURLParameter())}") {
                this.exclude(ContentType.Any)
                `header`(HttpHeaders.Accept, ContentType.Application.Json)
                if (fields != null) {
                  this.url.encodedParameters.append("fields", fields.encodeURLParameter())
                }
              }
              if (response.status.value != 200) throw ResponseException(response, "")
              return response.body()
            }
          }

          public class Post internal constructor(
            private val __client: HttpClient,
            private val _id: String,
          ) {
            public suspend operator fun invoke(fields: String? = null, body: BundleWrite.VersionBundle? = null): BundleRead.VersionBundle {
              val response = __client.post("admin/customFieldSettings/bundles/version/${checkedPathSegment(this._id.encodeURLParameter())}") {
                this.exclude(ContentType.Any)
                `header`(HttpHeaders.Accept, ContentType.Application.Json)
                if (fields != null) {
                  this.url.encodedParameters.append("fields", fields.encodeURLParameter())
                }
                body?.let {
                  contentType(ContentType.Application.Json)
                  setBody(it)
                }
              }
              if (response.status.value != 200) throw ResponseException(response, "")
              return response.body()
            }
          }

          public class Values internal constructor(
            private val __client: HttpClient,
            private val _id: String,
          ) {
            public val `get`: Get = Get(__client, _id)

            public val post: Post = Post(__client, _id)

            public fun versionBundleElementId(versionBundleElementId: String): VersionBundleElementIdPath = VersionBundleElementIdPath(__client, _id, versionBundleElementId)

            public class Get internal constructor(
              private val __client: HttpClient,
              private val _id: String,
            ) {
              public suspend operator fun invoke(
                fields: String? = null,
                skip: Int? = null,
                top: Int? = null,
              ): List<BundleElementRead.VersionBundleElement> {
                val response = __client.get("admin/customFieldSettings/bundles/version/${checkedPathSegment(this._id.encodeURLParameter())}/values") {
                  this.exclude(ContentType.Any)
                  `header`(HttpHeaders.Accept, ContentType.Application.Json)
                  if (fields != null) {
                    this.url.encodedParameters.append("fields", fields.encodeURLParameter())
                  }
                  if (skip != null) {
                    this.url.encodedParameters.append("%24skip", skip.toString())
                  }
                  if (top != null) {
                    this.url.encodedParameters.append("%24top", top.toString())
                  }
                }
                if (response.status.value != 200) throw ResponseException(response, "")
                return response.body()
              }
            }

            public class Post internal constructor(
              private val __client: HttpClient,
              private val _id: String,
            ) {
              public suspend operator fun invoke(fields: String? = null, body: BundleElementWrite.VersionBundleElement? = null): BundleElementRead.VersionBundleElement {
                val response = __client.post("admin/customFieldSettings/bundles/version/${checkedPathSegment(this._id.encodeURLParameter())}/values") {
                  this.exclude(ContentType.Any)
                  `header`(HttpHeaders.Accept, ContentType.Application.Json)
                  if (fields != null) {
                    this.url.encodedParameters.append("fields", fields.encodeURLParameter())
                  }
                  body?.let {
                    contentType(ContentType.Application.Json)
                    setBody(it)
                  }
                }
                if (response.status.value != 200) throw ResponseException(response, "")
                return response.body()
              }
            }

            public class VersionBundleElementIdPath internal constructor(
              private val __client: HttpClient,
              private val _id: String,
              private val _versionBundleElementId: String,
            ) {
              public val delete: Delete = Delete(__client, _id, _versionBundleElementId)

              public val `get`: Get = Get(__client, _id, _versionBundleElementId)

              public val post: Post = Post(__client, _id, _versionBundleElementId)

              public class Delete internal constructor(
                private val __client: HttpClient,
                private val _id: String,
                private val _versionBundleElementId: String,
              ) {
                public suspend operator fun invoke() {
                  val response = __client.delete("admin/customFieldSettings/bundles/version/${checkedPathSegment(this._id.encodeURLParameter())}/values/${checkedPathSegment(this._versionBundleElementId.encodeURLParameter())}")
                  if (response.status.value != 200) throw ResponseException(response, "")
                }
              }

              public class Get internal constructor(
                private val __client: HttpClient,
                private val _id: String,
                private val _versionBundleElementId: String,
              ) {
                public suspend operator fun invoke(fields: String? = null): BundleElementRead.VersionBundleElement {
                  val response = __client.get("admin/customFieldSettings/bundles/version/${checkedPathSegment(this._id.encodeURLParameter())}/values/${checkedPathSegment(this._versionBundleElementId.encodeURLParameter())}") {
                    this.exclude(ContentType.Any)
                    `header`(HttpHeaders.Accept, ContentType.Application.Json)
                    if (fields != null) {
                      this.url.encodedParameters.append("fields", fields.encodeURLParameter())
                    }
                  }
                  if (response.status.value != 200) throw ResponseException(response, "")
                  return response.body()
                }
              }

              public class Post internal constructor(
                private val __client: HttpClient,
                private val _id: String,
                private val _versionBundleElementId: String,
              ) {
                public suspend operator fun invoke(fields: String? = null, body: BundleElementWrite.VersionBundleElement? = null): BundleElementRead.VersionBundleElement {
                  val response = __client.post("admin/customFieldSettings/bundles/version/${checkedPathSegment(this._id.encodeURLParameter())}/values/${checkedPathSegment(this._versionBundleElementId.encodeURLParameter())}") {
                    this.exclude(ContentType.Any)
                    `header`(HttpHeaders.Accept, ContentType.Application.Json)
                    if (fields != null) {
                      this.url.encodedParameters.append("fields", fields.encodeURLParameter())
                    }
                    body?.let {
                      contentType(ContentType.Application.Json)
                      setBody(it)
                    }
                  }
                  if (response.status.value != 200) throw ResponseException(response, "")
                  return response.body()
                }
              }
            }
          }
        }
      }
    }

    public class CustomFields internal constructor(
      private val __client: HttpClient,
    ) {
      public val `get`: Get = Get(__client)

      public val post: Post = Post(__client)

      public fun id(id: String): IdPath = IdPath(__client, id)

      public class Get internal constructor(
        private val __client: HttpClient,
      ) {
        public suspend operator fun invoke(
          fields: String? = null,
          skip: Int? = null,
          top: Int? = null,
        ): List<CustomFieldRead> {
          val response = __client.get("admin/customFieldSettings/customFields") {
            this.exclude(ContentType.Any)
            `header`(HttpHeaders.Accept, ContentType.Application.Json)
            if (fields != null) {
              this.url.encodedParameters.append("fields", fields.encodeURLParameter())
            }
            if (skip != null) {
              this.url.encodedParameters.append("%24skip", skip.toString())
            }
            if (top != null) {
              this.url.encodedParameters.append("%24top", top.toString())
            }
          }
          if (response.status.value != 200) throw ResponseException(response, "")
          return response.body()
        }
      }

      public class Post internal constructor(
        private val __client: HttpClient,
      ) {
        public suspend operator fun invoke(fields: String? = null, body: CustomFieldWrite? = null): CustomFieldRead {
          val response = __client.post("admin/customFieldSettings/customFields") {
            this.exclude(ContentType.Any)
            `header`(HttpHeaders.Accept, ContentType.Application.Json)
            if (fields != null) {
              this.url.encodedParameters.append("fields", fields.encodeURLParameter())
            }
            body?.let {
              contentType(ContentType.Application.Json)
              setBody(it)
            }
          }
          if (response.status.value != 200) throw ResponseException(response, "")
          return response.body()
        }
      }

      public class IdPath internal constructor(
        private val __client: HttpClient,
        private val _id: String,
      ) {
        public val delete: Delete = Delete(__client, _id)

        public val `get`: Get = Get(__client, _id)

        public val post: Post = Post(__client, _id)

        public val fieldDefaults: FieldDefaults = FieldDefaults(__client, _id)

        public val instances: Instances = Instances(__client, _id)

        public class Delete internal constructor(
          private val __client: HttpClient,
          private val _id: String,
        ) {
          public suspend operator fun invoke() {
            val response = __client.delete("admin/customFieldSettings/customFields/${checkedPathSegment(this._id.encodeURLParameter())}")
            if (response.status.value != 200) throw ResponseException(response, "")
          }
        }

        public class Get internal constructor(
          private val __client: HttpClient,
          private val _id: String,
        ) {
          public suspend operator fun invoke(fields: String? = null): CustomFieldRead {
            val response = __client.get("admin/customFieldSettings/customFields/${checkedPathSegment(this._id.encodeURLParameter())}") {
              this.exclude(ContentType.Any)
              `header`(HttpHeaders.Accept, ContentType.Application.Json)
              if (fields != null) {
                this.url.encodedParameters.append("fields", fields.encodeURLParameter())
              }
            }
            if (response.status.value != 200) throw ResponseException(response, "")
            return response.body()
          }
        }

        public class Post internal constructor(
          private val __client: HttpClient,
          private val _id: String,
        ) {
          public suspend operator fun invoke(fields: String? = null, body: CustomFieldWrite? = null): CustomFieldRead {
            val response = __client.post("admin/customFieldSettings/customFields/${checkedPathSegment(this._id.encodeURLParameter())}") {
              this.exclude(ContentType.Any)
              `header`(HttpHeaders.Accept, ContentType.Application.Json)
              if (fields != null) {
                this.url.encodedParameters.append("fields", fields.encodeURLParameter())
              }
              body?.let {
                contentType(ContentType.Application.Json)
                setBody(it)
              }
            }
            if (response.status.value != 200) throw ResponseException(response, "")
            return response.body()
          }
        }

        public class FieldDefaults internal constructor(
          private val __client: HttpClient,
          private val _id: String,
        ) {
          public val `get`: Get = Get(__client, _id)

          public val post: Post = Post(__client, _id)

          public class Get internal constructor(
            private val __client: HttpClient,
            private val _id: String,
          ) {
            public suspend operator fun invoke(fields: String? = null): CustomFieldDefaultsRead {
              val response = __client.get("admin/customFieldSettings/customFields/${checkedPathSegment(this._id.encodeURLParameter())}/fieldDefaults") {
                this.exclude(ContentType.Any)
                `header`(HttpHeaders.Accept, ContentType.Application.Json)
                if (fields != null) {
                  this.url.encodedParameters.append("fields", fields.encodeURLParameter())
                }
              }
              if (response.status.value != 200) throw ResponseException(response, "")
              return response.body()
            }
          }

          public class Post internal constructor(
            private val __client: HttpClient,
            private val _id: String,
          ) {
            public suspend operator fun invoke(fields: String? = null, body: CustomFieldDefaultsWrite? = null): CustomFieldDefaultsRead {
              val response = __client.post("admin/customFieldSettings/customFields/${checkedPathSegment(this._id.encodeURLParameter())}/fieldDefaults") {
                this.exclude(ContentType.Any)
                `header`(HttpHeaders.Accept, ContentType.Application.Json)
                if (fields != null) {
                  this.url.encodedParameters.append("fields", fields.encodeURLParameter())
                }
                body?.let {
                  contentType(ContentType.Application.Json)
                  setBody(it)
                }
              }
              if (response.status.value != 200) throw ResponseException(response, "")
              return response.body()
            }
          }
        }

        public class Instances internal constructor(
          private val __client: HttpClient,
          private val _id: String,
        ) {
          public val `get`: Get = Get(__client, _id)

          public class Get internal constructor(
            private val __client: HttpClient,
            private val _id: String,
          ) {
            public suspend operator fun invoke(
              fields: String? = null,
              skip: Int? = null,
              top: Int? = null,
            ): List<ProjectCustomFieldRead> {
              val response = __client.get("admin/customFieldSettings/customFields/${checkedPathSegment(this._id.encodeURLParameter())}/instances") {
                this.exclude(ContentType.Any)
                `header`(HttpHeaders.Accept, ContentType.Application.Json)
                if (fields != null) {
                  this.url.encodedParameters.append("fields", fields.encodeURLParameter())
                }
                if (skip != null) {
                  this.url.encodedParameters.append("%24skip", skip.toString())
                }
                if (top != null) {
                  this.url.encodedParameters.append("%24top", top.toString())
                }
              }
              if (response.status.value != 200) throw ResponseException(response, "")
              return response.body()
            }
          }
        }
      }
    }

    public class Types internal constructor(
      private val __client: HttpClient,
    ) {
      public val `get`: Get = Get(__client)

      public class Get internal constructor(
        private val __client: HttpClient,
      ) {
        public suspend operator fun invoke(
          fields: String? = null,
          skip: Int? = null,
          top: Int? = null,
        ): List<FieldTypeRead> {
          val response = __client.get("admin/customFieldSettings/types") {
            this.exclude(ContentType.Any)
            `header`(HttpHeaders.Accept, ContentType.Application.Json)
            if (fields != null) {
              this.url.encodedParameters.append("fields", fields.encodeURLParameter())
            }
            if (skip != null) {
              this.url.encodedParameters.append("%24skip", skip.toString())
            }
            if (top != null) {
              this.url.encodedParameters.append("%24top", top.toString())
            }
          }
          if (response.status.value != 200) throw ResponseException(response, "")
          return response.body()
        }
      }
    }
  }

  public class DatabaseBackup internal constructor(
    private val __client: HttpClient,
  ) {
    public val backups: Backups = Backups(__client)

    public val settings: Settings = Settings(__client)

    public class Backups internal constructor(
      private val __client: HttpClient,
    ) {
      public val `get`: Get = Get(__client)

      public fun id(id: String): IdPath = IdPath(__client, id)

      public class Get internal constructor(
        private val __client: HttpClient,
      ) {
        public suspend operator fun invoke(
          fields: String? = null,
          skip: Int? = null,
          top: Int? = null,
        ): List<BackupFile> {
          val response = __client.get("admin/databaseBackup/backups") {
            this.exclude(ContentType.Any)
            `header`(HttpHeaders.Accept, ContentType.Application.Json)
            if (fields != null) {
              this.url.encodedParameters.append("fields", fields.encodeURLParameter())
            }
            if (skip != null) {
              this.url.encodedParameters.append("%24skip", skip.toString())
            }
            if (top != null) {
              this.url.encodedParameters.append("%24top", top.toString())
            }
          }
          if (response.status.value != 200) throw ResponseException(response, "")
          return response.body()
        }
      }

      public class IdPath internal constructor(
        private val __client: HttpClient,
        private val _id: String,
      ) {
        public val `get`: Get = Get(__client, _id)

        public class Get internal constructor(
          private val __client: HttpClient,
          private val _id: String,
        ) {
          public suspend operator fun invoke(fields: String? = null): BackupFile {
            val response = __client.get("admin/databaseBackup/backups/${checkedPathSegment(this._id.encodeURLParameter())}") {
              this.exclude(ContentType.Any)
              `header`(HttpHeaders.Accept, ContentType.Application.Json)
              if (fields != null) {
                this.url.encodedParameters.append("fields", fields.encodeURLParameter())
              }
            }
            if (response.status.value != 200) throw ResponseException(response, "")
            return response.body()
          }
        }
      }
    }

    public class Settings internal constructor(
      private val __client: HttpClient,
    ) {
      public val `get`: Get = Get(__client)

      public val post: Post = Post(__client)

      public val backupStatus: BackupStatus = BackupStatus(__client)

      public class Get internal constructor(
        private val __client: HttpClient,
      ) {
        public suspend operator fun invoke(fields: String? = null): DatabaseBackupSettingsRead {
          val response = __client.get("admin/databaseBackup/settings") {
            this.exclude(ContentType.Any)
            `header`(HttpHeaders.Accept, ContentType.Application.Json)
            if (fields != null) {
              this.url.encodedParameters.append("fields", fields.encodeURLParameter())
            }
          }
          if (response.status.value != 200) throw ResponseException(response, "")
          return response.body()
        }
      }

      public class Post internal constructor(
        private val __client: HttpClient,
      ) {
        public suspend operator fun invoke(fields: String? = null, body: DatabaseBackupSettingsWrite? = null): DatabaseBackupSettingsRead {
          val response = __client.post("admin/databaseBackup/settings") {
            this.exclude(ContentType.Any)
            `header`(HttpHeaders.Accept, ContentType.Application.Json)
            if (fields != null) {
              this.url.encodedParameters.append("fields", fields.encodeURLParameter())
            }
            body?.let {
              contentType(ContentType.Application.Json)
              setBody(it)
            }
          }
          if (response.status.value != 200) throw ResponseException(response, "")
          return response.body()
        }
      }

      public class BackupStatus internal constructor(
        private val __client: HttpClient,
      ) {
        public val `get`: Get = Get(__client)

        public class Get internal constructor(
          private val __client: HttpClient,
        ) {
          public suspend operator fun invoke(fields: String? = null): io.youtrack.model.BackupStatus {
            val response = __client.get("admin/databaseBackup/settings/backupStatus") {
              this.exclude(ContentType.Any)
              `header`(HttpHeaders.Accept, ContentType.Application.Json)
              if (fields != null) {
                this.url.encodedParameters.append("fields", fields.encodeURLParameter())
              }
            }
            if (response.status.value != 200) throw ResponseException(response, "")
            return response.body()
          }
        }
      }
    }
  }

  public class GlobalSettings internal constructor(
    private val __client: HttpClient,
  ) {
    public val `get`: Get = Get(__client)

    public val post: Post = Post(__client)

    public val appearanceSettings: AppearanceSettings = AppearanceSettings(__client)

    public val license: License = License(__client)

    public val localeSettings: LocaleSettings = LocaleSettings(__client)

    public val notificationSettings: NotificationSettings = NotificationSettings(__client)

    public val restSettings: RestSettings = RestSettings(__client)

    public val systemSettings: SystemSettings = SystemSettings(__client)

    public class Get internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(fields: String? = null): GlobalSettingsRead {
        val response = __client.get("admin/globalSettings") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
          if (fields != null) {
            this.url.encodedParameters.append("fields", fields.encodeURLParameter())
          }
        }
        if (response.status.value != 200) throw ResponseException(response, "")
        return response.body()
      }
    }

    public class Post internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(fields: String? = null, body: GlobalSettingsWrite? = null): GlobalSettingsRead {
        val response = __client.post("admin/globalSettings") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
          if (fields != null) {
            this.url.encodedParameters.append("fields", fields.encodeURLParameter())
          }
          body?.let {
            contentType(ContentType.Application.Json)
            setBody(it)
          }
        }
        if (response.status.value != 200) throw ResponseException(response, "")
        return response.body()
      }
    }

    public class AppearanceSettings internal constructor(
      private val __client: HttpClient,
    ) {
      public val `get`: Get = Get(__client)

      public val post: Post = Post(__client)

      public class Get internal constructor(
        private val __client: HttpClient,
      ) {
        public suspend operator fun invoke(fields: String? = null): AppearanceSettingsRead {
          val response = __client.get("admin/globalSettings/appearanceSettings") {
            this.exclude(ContentType.Any)
            `header`(HttpHeaders.Accept, ContentType.Application.Json)
            if (fields != null) {
              this.url.encodedParameters.append("fields", fields.encodeURLParameter())
            }
          }
          if (response.status.value != 200) throw ResponseException(response, "")
          return response.body()
        }
      }

      public class Post internal constructor(
        private val __client: HttpClient,
      ) {
        public suspend operator fun invoke(fields: String? = null, body: AppearanceSettingsWrite? = null): AppearanceSettingsRead {
          val response = __client.post("admin/globalSettings/appearanceSettings") {
            this.exclude(ContentType.Any)
            `header`(HttpHeaders.Accept, ContentType.Application.Json)
            if (fields != null) {
              this.url.encodedParameters.append("fields", fields.encodeURLParameter())
            }
            body?.let {
              contentType(ContentType.Application.Json)
              setBody(it)
            }
          }
          if (response.status.value != 200) throw ResponseException(response, "")
          return response.body()
        }
      }
    }

    public class License internal constructor(
      private val __client: HttpClient,
    ) {
      public val `get`: Get = Get(__client)

      public val post: Post = Post(__client)

      public class Get internal constructor(
        private val __client: HttpClient,
      ) {
        public suspend operator fun invoke(fields: String? = null): LicenseRead {
          val response = __client.get("admin/globalSettings/license") {
            this.exclude(ContentType.Any)
            `header`(HttpHeaders.Accept, ContentType.Application.Json)
            if (fields != null) {
              this.url.encodedParameters.append("fields", fields.encodeURLParameter())
            }
          }
          if (response.status.value != 200) throw ResponseException(response, "")
          return response.body()
        }
      }

      public class Post internal constructor(
        private val __client: HttpClient,
      ) {
        public suspend operator fun invoke(fields: String? = null, body: LicenseWrite? = null): LicenseRead {
          val response = __client.post("admin/globalSettings/license") {
            this.exclude(ContentType.Any)
            `header`(HttpHeaders.Accept, ContentType.Application.Json)
            if (fields != null) {
              this.url.encodedParameters.append("fields", fields.encodeURLParameter())
            }
            body?.let {
              contentType(ContentType.Application.Json)
              setBody(it)
            }
          }
          if (response.status.value != 200) throw ResponseException(response, "")
          return response.body()
        }
      }
    }

    public class LocaleSettings internal constructor(
      private val __client: HttpClient,
    ) {
      public val `get`: Get = Get(__client)

      public val post: Post = Post(__client)

      public class Get internal constructor(
        private val __client: HttpClient,
      ) {
        public suspend operator fun invoke(fields: String? = null): LocaleSettingsRead {
          val response = __client.get("admin/globalSettings/localeSettings") {
            this.exclude(ContentType.Any)
            `header`(HttpHeaders.Accept, ContentType.Application.Json)
            if (fields != null) {
              this.url.encodedParameters.append("fields", fields.encodeURLParameter())
            }
          }
          if (response.status.value != 200) throw ResponseException(response, "")
          return response.body()
        }
      }

      public class Post internal constructor(
        private val __client: HttpClient,
      ) {
        public suspend operator fun invoke(fields: String? = null, body: LocaleSettingsWrite? = null): LocaleSettingsRead {
          val response = __client.post("admin/globalSettings/localeSettings") {
            this.exclude(ContentType.Any)
            `header`(HttpHeaders.Accept, ContentType.Application.Json)
            if (fields != null) {
              this.url.encodedParameters.append("fields", fields.encodeURLParameter())
            }
            body?.let {
              contentType(ContentType.Application.Json)
              setBody(it)
            }
          }
          if (response.status.value != 200) throw ResponseException(response, "")
          return response.body()
        }
      }
    }

    public class NotificationSettings internal constructor(
      private val __client: HttpClient,
    ) {
      public val `get`: Get = Get(__client)

      public val post: Post = Post(__client)

      public class Get internal constructor(
        private val __client: HttpClient,
      ) {
        public suspend operator fun invoke(fields: String? = null): NotificationSettingsRead {
          val response = __client.get("admin/globalSettings/notificationSettings") {
            this.exclude(ContentType.Any)
            `header`(HttpHeaders.Accept, ContentType.Application.Json)
            if (fields != null) {
              this.url.encodedParameters.append("fields", fields.encodeURLParameter())
            }
          }
          if (response.status.value != 200) throw ResponseException(response, "")
          return response.body()
        }
      }

      public class Post internal constructor(
        private val __client: HttpClient,
      ) {
        public suspend operator fun invoke(fields: String? = null, body: NotificationSettingsWrite? = null): NotificationSettingsRead {
          val response = __client.post("admin/globalSettings/notificationSettings") {
            this.exclude(ContentType.Any)
            `header`(HttpHeaders.Accept, ContentType.Application.Json)
            if (fields != null) {
              this.url.encodedParameters.append("fields", fields.encodeURLParameter())
            }
            body?.let {
              contentType(ContentType.Application.Json)
              setBody(it)
            }
          }
          if (response.status.value != 200) throw ResponseException(response, "")
          return response.body()
        }
      }
    }

    public class RestSettings internal constructor(
      private val __client: HttpClient,
    ) {
      public val `get`: Get = Get(__client)

      public val post: Post = Post(__client)

      public class Get internal constructor(
        private val __client: HttpClient,
      ) {
        public suspend operator fun invoke(fields: String? = null): RestCorsSettingsRead {
          val response = __client.get("admin/globalSettings/restSettings") {
            this.exclude(ContentType.Any)
            `header`(HttpHeaders.Accept, ContentType.Application.Json)
            if (fields != null) {
              this.url.encodedParameters.append("fields", fields.encodeURLParameter())
            }
          }
          if (response.status.value != 200) throw ResponseException(response, "")
          return response.body()
        }
      }

      public class Post internal constructor(
        private val __client: HttpClient,
      ) {
        public suspend operator fun invoke(fields: String? = null, body: RestCorsSettingsWrite? = null): RestCorsSettingsRead {
          val response = __client.post("admin/globalSettings/restSettings") {
            this.exclude(ContentType.Any)
            `header`(HttpHeaders.Accept, ContentType.Application.Json)
            if (fields != null) {
              this.url.encodedParameters.append("fields", fields.encodeURLParameter())
            }
            body?.let {
              contentType(ContentType.Application.Json)
              setBody(it)
            }
          }
          if (response.status.value != 200) throw ResponseException(response, "")
          return response.body()
        }
      }
    }

    public class SystemSettings internal constructor(
      private val __client: HttpClient,
    ) {
      public val `get`: Get = Get(__client)

      public val post: Post = Post(__client)

      public class Get internal constructor(
        private val __client: HttpClient,
      ) {
        public suspend operator fun invoke(fields: String? = null): SystemSettingsRead {
          val response = __client.get("admin/globalSettings/systemSettings") {
            this.exclude(ContentType.Any)
            `header`(HttpHeaders.Accept, ContentType.Application.Json)
            if (fields != null) {
              this.url.encodedParameters.append("fields", fields.encodeURLParameter())
            }
          }
          if (response.status.value != 200) throw ResponseException(response, "")
          return response.body()
        }
      }

      public class Post internal constructor(
        private val __client: HttpClient,
      ) {
        public suspend operator fun invoke(fields: String? = null, body: SystemSettingsWrite? = null): SystemSettingsRead {
          val response = __client.post("admin/globalSettings/systemSettings") {
            this.exclude(ContentType.Any)
            `header`(HttpHeaders.Accept, ContentType.Application.Json)
            if (fields != null) {
              this.url.encodedParameters.append("fields", fields.encodeURLParameter())
            }
            body?.let {
              contentType(ContentType.Application.Json)
              setBody(it)
            }
          }
          if (response.status.value != 200) throw ResponseException(response, "")
          return response.body()
        }
      }
    }
  }

  public class Projects internal constructor(
    private val __client: HttpClient,
  ) {
    public val `get`: Get = Get(__client)

    public val post: Post = Post(__client)

    public fun id(id: String): IdPath = IdPath(__client, id)

    public class Get internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(
        fields: String? = null,
        skip: Int? = null,
        top: Int? = null,
      ): List<IssueFolderRead.Project> {
        val response = __client.get("admin/projects") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
          if (fields != null) {
            this.url.encodedParameters.append("fields", fields.encodeURLParameter())
          }
          if (skip != null) {
            this.url.encodedParameters.append("%24skip", skip.toString())
          }
          if (top != null) {
            this.url.encodedParameters.append("%24top", top.toString())
          }
        }
        if (response.status.value != 200) throw ResponseException(response, "")
        return response.body()
      }
    }

    public class Post internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(
        template: String? = null,
        fields: String? = null,
        body: IssueFolderWrite.Project? = null,
      ): IssueFolderRead.Project {
        val response = __client.post("admin/projects") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
          if (template != null) {
            this.url.encodedParameters.append("template", template.encodeURLParameter())
          }
          if (fields != null) {
            this.url.encodedParameters.append("fields", fields.encodeURLParameter())
          }
          body?.let {
            contentType(ContentType.Application.Json)
            setBody(it)
          }
        }
        if (response.status.value != 200) throw ResponseException(response, "")
        return response.body()
      }
    }

    public class IdPath internal constructor(
      private val __client: HttpClient,
      private val _id: String,
    ) {
      public val delete: Delete = Delete(__client, _id)

      public val `get`: Get = Get(__client, _id)

      public val post: Post = Post(__client, _id)

      public val articles: Articles = Articles(__client, _id)

      public val customFields: CustomFields = CustomFields(__client, _id)

      public val issues: Issues = Issues(__client, _id)

      public val timeTrackingSettings: TimeTrackingSettings = TimeTrackingSettings(__client, _id)

      public class Delete internal constructor(
        private val __client: HttpClient,
        private val _id: String,
      ) {
        public suspend operator fun invoke() {
          val response = __client.delete("admin/projects/${checkedPathSegment(this._id.encodeURLParameter())}")
          if (response.status.value != 200) throw ResponseException(response, "")
        }
      }

      public class Get internal constructor(
        private val __client: HttpClient,
        private val _id: String,
      ) {
        public suspend operator fun invoke(fields: String? = null): IssueFolderRead.Project {
          val response = __client.get("admin/projects/${checkedPathSegment(this._id.encodeURLParameter())}") {
            this.exclude(ContentType.Any)
            `header`(HttpHeaders.Accept, ContentType.Application.Json)
            if (fields != null) {
              this.url.encodedParameters.append("fields", fields.encodeURLParameter())
            }
          }
          if (response.status.value != 200) throw ResponseException(response, "")
          return response.body()
        }
      }

      public class Post internal constructor(
        private val __client: HttpClient,
        private val _id: String,
      ) {
        public suspend operator fun invoke(fields: String? = null, body: IssueFolderWrite.Project? = null): IssueFolderRead.Project {
          val response = __client.post("admin/projects/${checkedPathSegment(this._id.encodeURLParameter())}") {
            this.exclude(ContentType.Any)
            `header`(HttpHeaders.Accept, ContentType.Application.Json)
            if (fields != null) {
              this.url.encodedParameters.append("fields", fields.encodeURLParameter())
            }
            body?.let {
              contentType(ContentType.Application.Json)
              setBody(it)
            }
          }
          if (response.status.value != 200) throw ResponseException(response, "")
          return response.body()
        }
      }

      public class Articles internal constructor(
        private val __client: HttpClient,
        private val _id: String,
      ) {
        public val `get`: Get = Get(__client, _id)

        public class Get internal constructor(
          private val __client: HttpClient,
          private val _id: String,
        ) {
          public suspend operator fun invoke(
            fields: String? = null,
            skip: Int? = null,
            top: Int? = null,
          ): List<BaseArticleRead.Article> {
            val response = __client.get("admin/projects/${checkedPathSegment(this._id.encodeURLParameter())}/articles") {
              this.exclude(ContentType.Any)
              `header`(HttpHeaders.Accept, ContentType.Application.Json)
              if (fields != null) {
                this.url.encodedParameters.append("fields", fields.encodeURLParameter())
              }
              if (skip != null) {
                this.url.encodedParameters.append("%24skip", skip.toString())
              }
              if (top != null) {
                this.url.encodedParameters.append("%24top", top.toString())
              }
            }
            if (response.status.value != 200) throw ResponseException(response, "")
            return response.body()
          }
        }
      }

      public class CustomFields internal constructor(
        private val __client: HttpClient,
        private val _id: String,
      ) {
        public val `get`: Get = Get(__client, _id)

        public val post: Post = Post(__client, _id)

        public fun projectCustomFieldId(projectCustomFieldId: String): ProjectCustomFieldIdPath = ProjectCustomFieldIdPath(__client, _id, projectCustomFieldId)

        public class Get internal constructor(
          private val __client: HttpClient,
          private val _id: String,
        ) {
          public suspend operator fun invoke(
            fields: String? = null,
            skip: Int? = null,
            top: Int? = null,
          ): List<ProjectCustomFieldRead> {
            val response = __client.get("admin/projects/${checkedPathSegment(this._id.encodeURLParameter())}/customFields") {
              this.exclude(ContentType.Any)
              `header`(HttpHeaders.Accept, ContentType.Application.Json)
              if (fields != null) {
                this.url.encodedParameters.append("fields", fields.encodeURLParameter())
              }
              if (skip != null) {
                this.url.encodedParameters.append("%24skip", skip.toString())
              }
              if (top != null) {
                this.url.encodedParameters.append("%24top", top.toString())
              }
            }
            if (response.status.value != 200) throw ResponseException(response, "")
            return response.body()
          }
        }

        public class Post internal constructor(
          private val __client: HttpClient,
          private val _id: String,
        ) {
          public suspend operator fun invoke(fields: String? = null, body: ProjectCustomFieldWrite? = null): ProjectCustomFieldRead {
            val response = __client.post("admin/projects/${checkedPathSegment(this._id.encodeURLParameter())}/customFields") {
              this.exclude(ContentType.Any)
              `header`(HttpHeaders.Accept, ContentType.Application.Json)
              if (fields != null) {
                this.url.encodedParameters.append("fields", fields.encodeURLParameter())
              }
              body?.let {
                contentType(ContentType.Application.Json)
                setBody(it)
              }
            }
            if (response.status.value != 200) throw ResponseException(response, "")
            return response.body()
          }
        }

        public class ProjectCustomFieldIdPath internal constructor(
          private val __client: HttpClient,
          private val _id: String,
          private val _projectCustomFieldId: String,
        ) {
          public val delete: Delete = Delete(__client, _id, _projectCustomFieldId)

          public val `get`: Get = Get(__client, _id, _projectCustomFieldId)

          public val post: Post = Post(__client, _id, _projectCustomFieldId)

          public class Delete internal constructor(
            private val __client: HttpClient,
            private val _id: String,
            private val _projectCustomFieldId: String,
          ) {
            public suspend operator fun invoke() {
              val response = __client.delete("admin/projects/${checkedPathSegment(this._id.encodeURLParameter())}/customFields/${checkedPathSegment(this._projectCustomFieldId.encodeURLParameter())}")
              if (response.status.value != 200) throw ResponseException(response, "")
            }
          }

          public class Get internal constructor(
            private val __client: HttpClient,
            private val _id: String,
            private val _projectCustomFieldId: String,
          ) {
            public suspend operator fun invoke(fields: String? = null): ProjectCustomFieldRead {
              val response = __client.get("admin/projects/${checkedPathSegment(this._id.encodeURLParameter())}/customFields/${checkedPathSegment(this._projectCustomFieldId.encodeURLParameter())}") {
                this.exclude(ContentType.Any)
                `header`(HttpHeaders.Accept, ContentType.Application.Json)
                if (fields != null) {
                  this.url.encodedParameters.append("fields", fields.encodeURLParameter())
                }
              }
              if (response.status.value != 200) throw ResponseException(response, "")
              return response.body()
            }
          }

          public class Post internal constructor(
            private val __client: HttpClient,
            private val _id: String,
            private val _projectCustomFieldId: String,
          ) {
            public suspend operator fun invoke(fields: String? = null, body: ProjectCustomFieldWrite? = null): ProjectCustomFieldRead {
              val response = __client.post("admin/projects/${checkedPathSegment(this._id.encodeURLParameter())}/customFields/${checkedPathSegment(this._projectCustomFieldId.encodeURLParameter())}") {
                this.exclude(ContentType.Any)
                `header`(HttpHeaders.Accept, ContentType.Application.Json)
                if (fields != null) {
                  this.url.encodedParameters.append("fields", fields.encodeURLParameter())
                }
                body?.let {
                  contentType(ContentType.Application.Json)
                  setBody(it)
                }
              }
              if (response.status.value != 200) throw ResponseException(response, "")
              return response.body()
            }
          }
        }
      }

      public class Issues internal constructor(
        private val __client: HttpClient,
        private val _id: String,
      ) {
        public val `get`: Get = Get(__client, _id)

        public val post: Post = Post(__client, _id)

        public fun issueId(issueId: String): IssueIdPath = IssueIdPath(__client, _id, issueId)

        public class Get internal constructor(
          private val __client: HttpClient,
          private val _id: String,
        ) {
          public suspend operator fun invoke(
            customFields: String? = null,
            fields: String? = null,
            skip: Int? = null,
            top: Int? = null,
          ): List<IssueRead> {
            val response = __client.get("admin/projects/${checkedPathSegment(this._id.encodeURLParameter())}/issues") {
              this.exclude(ContentType.Any)
              `header`(HttpHeaders.Accept, ContentType.Application.Json)
              if (customFields != null) {
                this.url.encodedParameters.append("customFields", customFields.encodeURLParameter())
              }
              if (fields != null) {
                this.url.encodedParameters.append("fields", fields.encodeURLParameter())
              }
              if (skip != null) {
                this.url.encodedParameters.append("%24skip", skip.toString())
              }
              if (top != null) {
                this.url.encodedParameters.append("%24top", top.toString())
              }
            }
            if (response.status.value != 200) throw ResponseException(response, "")
            return response.body()
          }
        }

        public class Post internal constructor(
          private val __client: HttpClient,
          private val _id: String,
        ) {
          public suspend operator fun invoke(
            muteUpdateNotifications: Boolean? = null,
            fields: String? = null,
            body: IssueWrite? = null,
          ): IssueRead {
            val response = __client.post("admin/projects/${checkedPathSegment(this._id.encodeURLParameter())}/issues") {
              this.exclude(ContentType.Any)
              `header`(HttpHeaders.Accept, ContentType.Application.Json)
              if (muteUpdateNotifications != null) {
                this.url.encodedParameters.append("muteUpdateNotifications", muteUpdateNotifications.toString())
              }
              if (fields != null) {
                this.url.encodedParameters.append("fields", fields.encodeURLParameter())
              }
              body?.let {
                contentType(ContentType.Application.Json)
                setBody(it)
              }
            }
            if (response.status.value != 200) throw ResponseException(response, "")
            return response.body()
          }
        }

        public class IssueIdPath internal constructor(
          private val __client: HttpClient,
          private val _id: String,
          private val _issueId: String,
        ) {
          public val delete: Delete = Delete(__client, _id, _issueId)

          public val `get`: Get = Get(__client, _id, _issueId)

          public val post: Post = Post(__client, _id, _issueId)

          public class Delete internal constructor(
            private val __client: HttpClient,
            private val _id: String,
            private val _issueId: String,
          ) {
            public suspend operator fun invoke() {
              val response = __client.delete("admin/projects/${checkedPathSegment(this._id.encodeURLParameter())}/issues/${checkedPathSegment(this._issueId.encodeURLParameter())}")
              if (response.status.value != 200) throw ResponseException(response, "")
            }
          }

          public class Get internal constructor(
            private val __client: HttpClient,
            private val _id: String,
            private val _issueId: String,
          ) {
            public suspend operator fun invoke(fields: String? = null): IssueRead {
              val response = __client.get("admin/projects/${checkedPathSegment(this._id.encodeURLParameter())}/issues/${checkedPathSegment(this._issueId.encodeURLParameter())}") {
                this.exclude(ContentType.Any)
                `header`(HttpHeaders.Accept, ContentType.Application.Json)
                if (fields != null) {
                  this.url.encodedParameters.append("fields", fields.encodeURLParameter())
                }
              }
              if (response.status.value != 200) throw ResponseException(response, "")
              return response.body()
            }
          }

          public class Post internal constructor(
            private val __client: HttpClient,
            private val _id: String,
            private val _issueId: String,
          ) {
            public suspend operator fun invoke(
              muteUpdateNotifications: Boolean? = null,
              fields: String? = null,
              body: IssueWrite? = null,
            ): IssueRead {
              val response = __client.post("admin/projects/${checkedPathSegment(this._id.encodeURLParameter())}/issues/${checkedPathSegment(this._issueId.encodeURLParameter())}") {
                this.exclude(ContentType.Any)
                `header`(HttpHeaders.Accept, ContentType.Application.Json)
                if (muteUpdateNotifications != null) {
                  this.url.encodedParameters.append("muteUpdateNotifications", muteUpdateNotifications.toString())
                }
                if (fields != null) {
                  this.url.encodedParameters.append("fields", fields.encodeURLParameter())
                }
                body?.let {
                  contentType(ContentType.Application.Json)
                  setBody(it)
                }
              }
              if (response.status.value != 200) throw ResponseException(response, "")
              return response.body()
            }
          }
        }
      }

      public class TimeTrackingSettings internal constructor(
        private val __client: HttpClient,
        private val _id: String,
      ) {
        public val `get`: Get = Get(__client, _id)

        public val post: Post = Post(__client, _id)

        public val workItemTypes: WorkItemTypes = WorkItemTypes(__client, _id)

        public class Get internal constructor(
          private val __client: HttpClient,
          private val _id: String,
        ) {
          public suspend operator fun invoke(fields: String? = null): ProjectTimeTrackingSettingsRead {
            val response = __client.get("admin/projects/${checkedPathSegment(this._id.encodeURLParameter())}/timeTrackingSettings") {
              this.exclude(ContentType.Any)
              `header`(HttpHeaders.Accept, ContentType.Application.Json)
              if (fields != null) {
                this.url.encodedParameters.append("fields", fields.encodeURLParameter())
              }
            }
            if (response.status.value != 200) throw ResponseException(response, "")
            return response.body()
          }
        }

        public class Post internal constructor(
          private val __client: HttpClient,
          private val _id: String,
        ) {
          public suspend operator fun invoke(fields: String? = null, body: ProjectTimeTrackingSettingsWrite? = null): ProjectTimeTrackingSettingsRead {
            val response = __client.post("admin/projects/${checkedPathSegment(this._id.encodeURLParameter())}/timeTrackingSettings") {
              this.exclude(ContentType.Any)
              `header`(HttpHeaders.Accept, ContentType.Application.Json)
              if (fields != null) {
                this.url.encodedParameters.append("fields", fields.encodeURLParameter())
              }
              body?.let {
                contentType(ContentType.Application.Json)
                setBody(it)
              }
            }
            if (response.status.value != 200) throw ResponseException(response, "")
            return response.body()
          }
        }

        public class WorkItemTypes internal constructor(
          private val __client: HttpClient,
          private val _id: String,
        ) {
          public val `get`: Get = Get(__client, _id)

          public val post: Post = Post(__client, _id)

          public fun workItemTypeId(workItemTypeId: String): WorkItemTypeIdPath = WorkItemTypeIdPath(__client, _id, workItemTypeId)

          public class Get internal constructor(
            private val __client: HttpClient,
            private val _id: String,
          ) {
            public suspend operator fun invoke(
              fields: String? = null,
              skip: Int? = null,
              top: Int? = null,
            ): List<WorkItemTypeRead> {
              val response = __client.get("admin/projects/${checkedPathSegment(this._id.encodeURLParameter())}/timeTrackingSettings/workItemTypes") {
                this.exclude(ContentType.Any)
                `header`(HttpHeaders.Accept, ContentType.Application.Json)
                if (fields != null) {
                  this.url.encodedParameters.append("fields", fields.encodeURLParameter())
                }
                if (skip != null) {
                  this.url.encodedParameters.append("%24skip", skip.toString())
                }
                if (top != null) {
                  this.url.encodedParameters.append("%24top", top.toString())
                }
              }
              if (response.status.value != 200) throw ResponseException(response, "")
              return response.body()
            }
          }

          public class Post internal constructor(
            private val __client: HttpClient,
            private val _id: String,
          ) {
            public suspend operator fun invoke(fields: String? = null, body: WorkItemTypeWrite? = null): WorkItemTypeRead {
              val response = __client.post("admin/projects/${checkedPathSegment(this._id.encodeURLParameter())}/timeTrackingSettings/workItemTypes") {
                this.exclude(ContentType.Any)
                `header`(HttpHeaders.Accept, ContentType.Application.Json)
                if (fields != null) {
                  this.url.encodedParameters.append("fields", fields.encodeURLParameter())
                }
                body?.let {
                  contentType(ContentType.Application.Json)
                  setBody(it)
                }
              }
              if (response.status.value != 200) throw ResponseException(response, "")
              return response.body()
            }
          }

          public class WorkItemTypeIdPath internal constructor(
            private val __client: HttpClient,
            private val _id: String,
            private val _workItemTypeId: String,
          ) {
            public val delete: Delete = Delete(__client, _id, _workItemTypeId)

            public val `get`: Get = Get(__client, _id, _workItemTypeId)

            public class Delete internal constructor(
              private val __client: HttpClient,
              private val _id: String,
              private val _workItemTypeId: String,
            ) {
              public suspend operator fun invoke() {
                val response = __client.delete("admin/projects/${checkedPathSegment(this._id.encodeURLParameter())}/timeTrackingSettings/workItemTypes/${checkedPathSegment(this._workItemTypeId.encodeURLParameter())}")
                if (response.status.value != 200) throw ResponseException(response, "")
              }
            }

            public class Get internal constructor(
              private val __client: HttpClient,
              private val _id: String,
              private val _workItemTypeId: String,
            ) {
              public suspend operator fun invoke(fields: String? = null): WorkItemTypeRead {
                val response = __client.get("admin/projects/${checkedPathSegment(this._id.encodeURLParameter())}/timeTrackingSettings/workItemTypes/${checkedPathSegment(this._workItemTypeId.encodeURLParameter())}") {
                  this.exclude(ContentType.Any)
                  `header`(HttpHeaders.Accept, ContentType.Application.Json)
                  if (fields != null) {
                    this.url.encodedParameters.append("fields", fields.encodeURLParameter())
                  }
                }
                if (response.status.value != 200) throw ResponseException(response, "")
                return response.body()
              }
            }
          }
        }
      }
    }
  }

  public class Telemetry internal constructor(
    private val __client: HttpClient,
  ) {
    public val `get`: Get = Get(__client)

    public class Get internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(fields: String? = null): io.youtrack.model.Telemetry {
        val response = __client.get("admin/telemetry") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
          if (fields != null) {
            this.url.encodedParameters.append("fields", fields.encodeURLParameter())
          }
        }
        if (response.status.value != 200) throw ResponseException(response, "")
        return response.body()
      }
    }
  }

  public class TimeTrackingSettings internal constructor(
    private val __client: HttpClient,
  ) {
    public val `get`: Get = Get(__client)

    public val workItemTypes: WorkItemTypes = WorkItemTypes(__client)

    public val workTimeSettings: WorkTimeSettings = WorkTimeSettings(__client)

    public class Get internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(fields: String? = null): GlobalTimeTrackingSettings {
        val response = __client.get("admin/timeTrackingSettings") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
          if (fields != null) {
            this.url.encodedParameters.append("fields", fields.encodeURLParameter())
          }
        }
        if (response.status.value != 200) throw ResponseException(response, "")
        return response.body()
      }
    }

    public class WorkItemTypes internal constructor(
      private val __client: HttpClient,
    ) {
      public val `get`: Get = Get(__client)

      public val post: Post = Post(__client)

      public fun workItemTypeId(workItemTypeId: String): WorkItemTypeIdPath = WorkItemTypeIdPath(__client, workItemTypeId)

      public class Get internal constructor(
        private val __client: HttpClient,
      ) {
        public suspend operator fun invoke(
          fields: String? = null,
          skip: Int? = null,
          top: Int? = null,
        ): List<WorkItemTypeRead> {
          val response = __client.get("admin/timeTrackingSettings/workItemTypes") {
            this.exclude(ContentType.Any)
            `header`(HttpHeaders.Accept, ContentType.Application.Json)
            if (fields != null) {
              this.url.encodedParameters.append("fields", fields.encodeURLParameter())
            }
            if (skip != null) {
              this.url.encodedParameters.append("%24skip", skip.toString())
            }
            if (top != null) {
              this.url.encodedParameters.append("%24top", top.toString())
            }
          }
          if (response.status.value != 200) throw ResponseException(response, "")
          return response.body()
        }
      }

      public class Post internal constructor(
        private val __client: HttpClient,
      ) {
        public suspend operator fun invoke(fields: String? = null, body: WorkItemTypeWrite? = null): WorkItemTypeRead {
          val response = __client.post("admin/timeTrackingSettings/workItemTypes") {
            this.exclude(ContentType.Any)
            `header`(HttpHeaders.Accept, ContentType.Application.Json)
            if (fields != null) {
              this.url.encodedParameters.append("fields", fields.encodeURLParameter())
            }
            body?.let {
              contentType(ContentType.Application.Json)
              setBody(it)
            }
          }
          if (response.status.value != 200) throw ResponseException(response, "")
          return response.body()
        }
      }

      public class WorkItemTypeIdPath internal constructor(
        private val __client: HttpClient,
        private val _workItemTypeId: String,
      ) {
        public val delete: Delete = Delete(__client, _workItemTypeId)

        public val `get`: Get = Get(__client, _workItemTypeId)

        public val post: Post = Post(__client, _workItemTypeId)

        public class Delete internal constructor(
          private val __client: HttpClient,
          private val _workItemTypeId: String,
        ) {
          public suspend operator fun invoke() {
            val response = __client.delete("admin/timeTrackingSettings/workItemTypes/${checkedPathSegment(this._workItemTypeId.encodeURLParameter())}")
            if (response.status.value != 200) throw ResponseException(response, "")
          }
        }

        public class Get internal constructor(
          private val __client: HttpClient,
          private val _workItemTypeId: String,
        ) {
          public suspend operator fun invoke(fields: String? = null): WorkItemTypeRead {
            val response = __client.get("admin/timeTrackingSettings/workItemTypes/${checkedPathSegment(this._workItemTypeId.encodeURLParameter())}") {
              this.exclude(ContentType.Any)
              `header`(HttpHeaders.Accept, ContentType.Application.Json)
              if (fields != null) {
                this.url.encodedParameters.append("fields", fields.encodeURLParameter())
              }
            }
            if (response.status.value != 200) throw ResponseException(response, "")
            return response.body()
          }
        }

        public class Post internal constructor(
          private val __client: HttpClient,
          private val _workItemTypeId: String,
        ) {
          public suspend operator fun invoke(fields: String? = null, body: WorkItemTypeWrite? = null): WorkItemTypeRead {
            val response = __client.post("admin/timeTrackingSettings/workItemTypes/${checkedPathSegment(this._workItemTypeId.encodeURLParameter())}") {
              this.exclude(ContentType.Any)
              `header`(HttpHeaders.Accept, ContentType.Application.Json)
              if (fields != null) {
                this.url.encodedParameters.append("fields", fields.encodeURLParameter())
              }
              body?.let {
                contentType(ContentType.Application.Json)
                setBody(it)
              }
            }
            if (response.status.value != 200) throw ResponseException(response, "")
            return response.body()
          }
        }
      }
    }

    public class WorkTimeSettings internal constructor(
      private val __client: HttpClient,
    ) {
      public val `get`: Get = Get(__client)

      public val post: Post = Post(__client)

      public class Get internal constructor(
        private val __client: HttpClient,
      ) {
        public suspend operator fun invoke(fields: String? = null): WorkTimeSettingsRead {
          val response = __client.get("admin/timeTrackingSettings/workTimeSettings") {
            this.exclude(ContentType.Any)
            `header`(HttpHeaders.Accept, ContentType.Application.Json)
            if (fields != null) {
              this.url.encodedParameters.append("fields", fields.encodeURLParameter())
            }
          }
          if (response.status.value != 200) throw ResponseException(response, "")
          return response.body()
        }
      }

      public class Post internal constructor(
        private val __client: HttpClient,
      ) {
        public suspend operator fun invoke(fields: String? = null, body: WorkTimeSettingsWrite? = null): WorkTimeSettingsRead {
          val response = __client.post("admin/timeTrackingSettings/workTimeSettings") {
            this.exclude(ContentType.Any)
            `header`(HttpHeaders.Accept, ContentType.Application.Json)
            if (fields != null) {
              this.url.encodedParameters.append("fields", fields.encodeURLParameter())
            }
            body?.let {
              contentType(ContentType.Application.Json)
              setBody(it)
            }
          }
          if (response.status.value != 200) throw ResponseException(response, "")
          return response.body()
        }
      }
    }
  }
}

private fun checkedPathSegment(segment: String): String {
  require(segment.isNotEmpty() && segment != "." && segment != "..") { "Path parameter expands to an empty or dot segment" }
  return segment
}
