package io.youtrack.api

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.ResponseException
import io.ktor.client.plugins.contentnegotiation.exclude
import io.ktor.client.request.`get`
import io.ktor.client.request.`header`
import io.ktor.client.request.delete
import io.ktor.client.request.forms.MultiPartFormDataContent
import io.ktor.client.request.forms.formData
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.http.encodeURLParameter
import io.youtrack.api.multipart.FilePart
import io.youtrack.model.ActivityCursorPage
import io.youtrack.model.ActivityItem
import io.youtrack.model.BaseWorkItemRead
import io.youtrack.model.BaseWorkItemWrite
import io.youtrack.model.IssueAttachmentRead
import io.youtrack.model.IssueAttachmentWrite
import io.youtrack.model.IssueCommentRead
import io.youtrack.model.IssueCommentWrite
import io.youtrack.model.IssueCustomFieldRead
import io.youtrack.model.IssueCustomFieldWrite
import io.youtrack.model.IssueFolderRead
import io.youtrack.model.IssueFolderWrite
import io.youtrack.model.IssueLink
import io.youtrack.model.IssueRead
import io.youtrack.model.IssueTimeTracker
import io.youtrack.model.IssueWrite
import io.youtrack.model.ReactionRead
import io.youtrack.model.ReactionWrite
import io.youtrack.model.SprintRead
import io.youtrack.model.VcsChangeRead
import io.youtrack.model.VcsChangeWrite
import kotlin.Boolean
import kotlin.ByteArray
import kotlin.Int
import kotlin.String
import kotlin.collections.List

public class Issues internal constructor(
  private val __client: HttpClient,
) {
  public val `get`: Get = Get(__client)

  public val post: Post = Post(__client)

  public fun id(id: String): IdPath = IdPath(__client, id)

  public class Get internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(
      query: String? = null,
      customFields: String? = null,
      fields: String? = null,
      skip: Int? = null,
      top: Int? = null,
    ): List<IssueRead> {
      val response = __client.get("issues") {
        this.exclude(ContentType.Any)
        `header`(HttpHeaders.Accept, ContentType.Application.Json)
        if (query != null) {
          this.url.encodedParameters.append("query", query.encodeURLParameter())
        }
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
  ) {
    public suspend operator fun invoke(
      draftId: String? = null,
      muteUpdateNotifications: Boolean? = null,
      fields: String? = null,
      body: IssueWrite? = null,
    ): IssueRead {
      val response = __client.post("issues") {
        this.exclude(ContentType.Any)
        `header`(HttpHeaders.Accept, ContentType.Application.Json)
        if (draftId != null) {
          this.url.encodedParameters.append("draftId", draftId.encodeURLParameter())
        }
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

  public class IdPath internal constructor(
    private val __client: HttpClient,
    private val _id: String,
  ) {
    public val delete: Delete = Delete(__client, _id)

    public val `get`: Get = Get(__client, _id)

    public val post: Post = Post(__client, _id)

    public val activities: Activities = Activities(__client, _id)

    public val activitiesPage: ActivitiesPage = ActivitiesPage(__client, _id)

    public val attachments: Attachments = Attachments(__client, _id)

    public val comments: Comments = Comments(__client, _id)

    public val customFields: CustomFields = CustomFields(__client, _id)

    public val links: Links = Links(__client, _id)

    public val project: Project = Project(__client, _id)

    public val sprints: Sprints = Sprints(__client, _id)

    public val tags: Tags = Tags(__client, _id)

    public val timeTracking: TimeTracking = TimeTracking(__client, _id)

    public val vcsChanges: VcsChanges = VcsChanges(__client, _id)

    public class Delete internal constructor(
      private val __client: HttpClient,
      private val _id: String,
    ) {
      public suspend operator fun invoke() {
        val response = __client.delete("issues/${checkedPathSegment(this._id.encodeURLParameter())}")
        if (response.status.value != 200) throw ResponseException(response, "")
      }
    }

    public class Get internal constructor(
      private val __client: HttpClient,
      private val _id: String,
    ) {
      public suspend operator fun invoke(fields: String? = null): IssueRead {
        val response = __client.get("issues/${checkedPathSegment(this._id.encodeURLParameter())}") {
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
      public suspend operator fun invoke(
        muteUpdateNotifications: Boolean? = null,
        fields: String? = null,
        body: IssueWrite? = null,
      ): IssueRead {
        val response = __client.post("issues/${checkedPathSegment(this._id.encodeURLParameter())}") {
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

    public class Activities internal constructor(
      private val __client: HttpClient,
      private val _id: String,
    ) {
      public val `get`: Get = Get(__client, _id)

      public fun activityItemId(activityItemId: String): ActivityItemIdPath = ActivityItemIdPath(__client, _id, activityItemId)

      public class Get internal constructor(
        private val __client: HttpClient,
        private val _id: String,
      ) {
        public suspend operator fun invoke(
          categories: String? = null,
          reverse: Boolean? = null,
          start: String? = null,
          end: String? = null,
          author: String? = null,
          fields: String? = null,
          skip: Int? = null,
          top: Int? = null,
        ): List<ActivityItem> {
          val response = __client.get("issues/${checkedPathSegment(this._id.encodeURLParameter())}/activities") {
            this.exclude(ContentType.Any)
            `header`(HttpHeaders.Accept, ContentType.Application.Json)
            if (categories != null) {
              this.url.encodedParameters.append("categories", categories.encodeURLParameter())
            }
            if (reverse != null) {
              this.url.encodedParameters.append("reverse", reverse.toString())
            }
            if (start != null) {
              this.url.encodedParameters.append("start", start.encodeURLParameter())
            }
            if (end != null) {
              this.url.encodedParameters.append("end", end.encodeURLParameter())
            }
            if (author != null) {
              this.url.encodedParameters.append("author", author.encodeURLParameter())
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

      public class ActivityItemIdPath internal constructor(
        private val __client: HttpClient,
        private val _id: String,
        private val _activityItemId: String,
      ) {
        public val `get`: Get = Get(__client, _id, _activityItemId)

        public class Get internal constructor(
          private val __client: HttpClient,
          private val _id: String,
          private val _activityItemId: String,
        ) {
          public suspend operator fun invoke(fields: String? = null): ActivityItem {
            val response = __client.get("issues/${checkedPathSegment(this._id.encodeURLParameter())}/activities/${checkedPathSegment(this._activityItemId.encodeURLParameter())}") {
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

    public class ActivitiesPage internal constructor(
      private val __client: HttpClient,
      private val _id: String,
    ) {
      public val `get`: Get = Get(__client, _id)

      public class Get internal constructor(
        private val __client: HttpClient,
        private val _id: String,
      ) {
        public suspend operator fun invoke(
          categories: String? = null,
          reverse: Boolean? = null,
          start: String? = null,
          end: String? = null,
          author: String? = null,
          cursor: String? = null,
          activityId: String? = null,
          fields: String? = null,
        ): ActivityCursorPage {
          val response = __client.get("issues/${checkedPathSegment(this._id.encodeURLParameter())}/activitiesPage") {
            this.exclude(ContentType.Any)
            `header`(HttpHeaders.Accept, ContentType.Application.Json)
            if (categories != null) {
              this.url.encodedParameters.append("categories", categories.encodeURLParameter())
            }
            if (reverse != null) {
              this.url.encodedParameters.append("reverse", reverse.toString())
            }
            if (start != null) {
              this.url.encodedParameters.append("start", start.encodeURLParameter())
            }
            if (end != null) {
              this.url.encodedParameters.append("end", end.encodeURLParameter())
            }
            if (author != null) {
              this.url.encodedParameters.append("author", author.encodeURLParameter())
            }
            if (cursor != null) {
              this.url.encodedParameters.append("cursor", cursor.encodeURLParameter())
            }
            if (activityId != null) {
              this.url.encodedParameters.append("activityId", activityId.encodeURLParameter())
            }
            if (fields != null) {
              this.url.encodedParameters.append("fields", fields.encodeURLParameter())
            }
          }
          if (response.status.value != 200) throw ResponseException(response, "")
          return response.body()
        }
      }
    }

    public class Attachments internal constructor(
      private val __client: HttpClient,
      private val _id: String,
    ) {
      public val `get`: Get = Get(__client, _id)

      public val post: Post = Post(__client, _id)

      public fun issueAttachmentId(issueAttachmentId: String): IssueAttachmentIdPath = IssueAttachmentIdPath(__client, _id, issueAttachmentId)

      public class Get internal constructor(
        private val __client: HttpClient,
        private val _id: String,
      ) {
        public suspend operator fun invoke(
          fields: String? = null,
          skip: Int? = null,
          top: Int? = null,
        ): List<IssueAttachmentRead> {
          val response = __client.get("issues/${checkedPathSegment(this._id.encodeURLParameter())}/attachments") {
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
        public suspend operator fun invoke(muteUpdateNotifications: Boolean? = null, fields: String? = null): List<IssueAttachmentRead> {
          val response = __client.post("issues/${checkedPathSegment(this._id.encodeURLParameter())}/attachments") {
            this.exclude(ContentType.Any)
            `header`(HttpHeaders.Accept, ContentType.Application.Json)
            if (muteUpdateNotifications != null) {
              this.url.encodedParameters.append("muteUpdateNotifications", muteUpdateNotifications.toString())
            }
            if (fields != null) {
              this.url.encodedParameters.append("fields", fields.encodeURLParameter())
            }
          }
          if (response.status.value != 200) throw ResponseException(response, "")
          return response.body()
        }

        public suspend operator fun invoke(
          muteUpdateNotifications: Boolean? = null,
          fields: String? = null,
          files0: ByteArray? = null,
        ): List<IssueAttachmentRead> {
          val response = __client.post("issues/${checkedPathSegment(this._id.encodeURLParameter())}/attachments") {
            this.exclude(ContentType.Any)
            `header`(HttpHeaders.Accept, ContentType.Application.Json)
            if (muteUpdateNotifications != null) {
              this.url.encodedParameters.append("muteUpdateNotifications", muteUpdateNotifications.toString())
            }
            if (fields != null) {
              this.url.encodedParameters.append("fields", fields.encodeURLParameter())
            }
            setBody(MultiPartFormDataContent(formData {
              if (files0 != null) {
                append("files[0]", files0)
              }
            }))
          }
          if (response.status.value != 200) throw ResponseException(response, "")
          return response.body()
        }

        public suspend fun multipartFiles(
          muteUpdateNotifications: Boolean? = null,
          fields: String? = null,
          files0: FilePart? = null,
        ): List<IssueAttachmentRead> {
          val response = __client.post("issues/${checkedPathSegment(this._id.encodeURLParameter())}/attachments") {
            this.exclude(ContentType.Any)
            `header`(HttpHeaders.Accept, ContentType.Application.Json)
            if (muteUpdateNotifications != null) {
              this.url.encodedParameters.append("muteUpdateNotifications", muteUpdateNotifications.toString())
            }
            if (fields != null) {
              this.url.encodedParameters.append("fields", fields.encodeURLParameter())
            }
            setBody(MultiPartFormDataContent(formData {
              if (files0 != null) {
                files0.appendTo(this, "files[0]")
              }
            }))
          }
          if (response.status.value != 200) throw ResponseException(response, "")
          return response.body()
        }
      }

      public class IssueAttachmentIdPath internal constructor(
        private val __client: HttpClient,
        private val _id: String,
        private val _issueAttachmentId: String,
      ) {
        public val delete: Delete = Delete(__client, _id, _issueAttachmentId)

        public val `get`: Get = Get(__client, _id, _issueAttachmentId)

        public val post: Post = Post(__client, _id, _issueAttachmentId)

        public class Delete internal constructor(
          private val __client: HttpClient,
          private val _id: String,
          private val _issueAttachmentId: String,
        ) {
          public suspend operator fun invoke() {
            val response = __client.delete("issues/${checkedPathSegment(this._id.encodeURLParameter())}/attachments/${checkedPathSegment(this._issueAttachmentId.encodeURLParameter())}")
            if (response.status.value != 200) throw ResponseException(response, "")
          }
        }

        public class Get internal constructor(
          private val __client: HttpClient,
          private val _id: String,
          private val _issueAttachmentId: String,
        ) {
          public suspend operator fun invoke(fields: String? = null): IssueAttachmentRead {
            val response = __client.get("issues/${checkedPathSegment(this._id.encodeURLParameter())}/attachments/${checkedPathSegment(this._issueAttachmentId.encodeURLParameter())}") {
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
          private val _issueAttachmentId: String,
        ) {
          public suspend operator fun invoke(fields: String? = null, body: IssueAttachmentWrite? = null): IssueAttachmentRead {
            val response = __client.post("issues/${checkedPathSegment(this._id.encodeURLParameter())}/attachments/${checkedPathSegment(this._issueAttachmentId.encodeURLParameter())}") {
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

    public class Comments internal constructor(
      private val __client: HttpClient,
      private val _id: String,
    ) {
      public val `get`: Get = Get(__client, _id)

      public val post: Post = Post(__client, _id)

      public fun issueCommentId(issueCommentId: String): IssueCommentIdPath = IssueCommentIdPath(__client, _id, issueCommentId)

      public class Get internal constructor(
        private val __client: HttpClient,
        private val _id: String,
      ) {
        public suspend operator fun invoke(
          fields: String? = null,
          skip: Int? = null,
          top: Int? = null,
        ): List<IssueCommentRead> {
          val response = __client.get("issues/${checkedPathSegment(this._id.encodeURLParameter())}/comments") {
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
        public suspend operator fun invoke(
          draftId: String? = null,
          muteUpdateNotifications: Boolean? = null,
          fields: String? = null,
          body: IssueCommentWrite? = null,
        ): IssueCommentRead {
          val response = __client.post("issues/${checkedPathSegment(this._id.encodeURLParameter())}/comments") {
            this.exclude(ContentType.Any)
            `header`(HttpHeaders.Accept, ContentType.Application.Json)
            if (draftId != null) {
              this.url.encodedParameters.append("draftId", draftId.encodeURLParameter())
            }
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

      public class IssueCommentIdPath internal constructor(
        private val __client: HttpClient,
        private val _id: String,
        private val _issueCommentId: String,
      ) {
        public val delete: Delete = Delete(__client, _id, _issueCommentId)

        public val `get`: Get = Get(__client, _id, _issueCommentId)

        public val post: Post = Post(__client, _id, _issueCommentId)

        public val reactions: Reactions = Reactions(__client, _id, _issueCommentId)

        public class Delete internal constructor(
          private val __client: HttpClient,
          private val _id: String,
          private val _issueCommentId: String,
        ) {
          public suspend operator fun invoke() {
            val response = __client.delete("issues/${checkedPathSegment(this._id.encodeURLParameter())}/comments/${checkedPathSegment(this._issueCommentId.encodeURLParameter())}")
            if (response.status.value != 200) throw ResponseException(response, "")
          }
        }

        public class Get internal constructor(
          private val __client: HttpClient,
          private val _id: String,
          private val _issueCommentId: String,
        ) {
          public suspend operator fun invoke(fields: String? = null): IssueCommentRead {
            val response = __client.get("issues/${checkedPathSegment(this._id.encodeURLParameter())}/comments/${checkedPathSegment(this._issueCommentId.encodeURLParameter())}") {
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
          private val _issueCommentId: String,
        ) {
          public suspend operator fun invoke(
            muteUpdateNotifications: Boolean? = null,
            fields: String? = null,
            body: IssueCommentWrite? = null,
          ): IssueCommentRead {
            val response = __client.post("issues/${checkedPathSegment(this._id.encodeURLParameter())}/comments/${checkedPathSegment(this._issueCommentId.encodeURLParameter())}") {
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

        public class Reactions internal constructor(
          private val __client: HttpClient,
          private val _id: String,
          private val _issueCommentId: String,
        ) {
          public val `get`: Get = Get(__client, _id, _issueCommentId)

          public val post: Post = Post(__client, _id, _issueCommentId)

          public fun reactionId(reactionId: String): ReactionIdPath = ReactionIdPath(__client, _id, _issueCommentId, reactionId)

          public class Get internal constructor(
            private val __client: HttpClient,
            private val _id: String,
            private val _issueCommentId: String,
          ) {
            public suspend operator fun invoke(
              fields: String? = null,
              skip: Int? = null,
              top: Int? = null,
            ): List<ReactionRead> {
              val response = __client.get("issues/${checkedPathSegment(this._id.encodeURLParameter())}/comments/${checkedPathSegment(this._issueCommentId.encodeURLParameter())}/reactions") {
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
            private val _issueCommentId: String,
          ) {
            public suspend operator fun invoke(fields: String? = null, body: ReactionWrite? = null): ReactionRead {
              val response = __client.post("issues/${checkedPathSegment(this._id.encodeURLParameter())}/comments/${checkedPathSegment(this._issueCommentId.encodeURLParameter())}/reactions") {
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

          public class ReactionIdPath internal constructor(
            private val __client: HttpClient,
            private val _id: String,
            private val _issueCommentId: String,
            private val _reactionId: String,
          ) {
            public val delete: Delete = Delete(__client, _id, _issueCommentId, _reactionId)

            public val `get`: Get = Get(__client, _id, _issueCommentId, _reactionId)

            public class Delete internal constructor(
              private val __client: HttpClient,
              private val _id: String,
              private val _issueCommentId: String,
              private val _reactionId: String,
            ) {
              public suspend operator fun invoke() {
                val response = __client.delete("issues/${checkedPathSegment(this._id.encodeURLParameter())}/comments/${checkedPathSegment(this._issueCommentId.encodeURLParameter())}/reactions/${checkedPathSegment(this._reactionId.encodeURLParameter())}")
                if (response.status.value != 200) throw ResponseException(response, "")
              }
            }

            public class Get internal constructor(
              private val __client: HttpClient,
              private val _id: String,
              private val _issueCommentId: String,
              private val _reactionId: String,
            ) {
              public suspend operator fun invoke(fields: String? = null): ReactionRead {
                val response = __client.get("issues/${checkedPathSegment(this._id.encodeURLParameter())}/comments/${checkedPathSegment(this._issueCommentId.encodeURLParameter())}/reactions/${checkedPathSegment(this._reactionId.encodeURLParameter())}") {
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

    public class CustomFields internal constructor(
      private val __client: HttpClient,
      private val _id: String,
    ) {
      public val `get`: Get = Get(__client, _id)

      public fun issueCustomFieldId(issueCustomFieldId: String): IssueCustomFieldIdPath = IssueCustomFieldIdPath(__client, _id, issueCustomFieldId)

      public class Get internal constructor(
        private val __client: HttpClient,
        private val _id: String,
      ) {
        public suspend operator fun invoke(
          fields: String? = null,
          skip: Int? = null,
          top: Int? = null,
        ): List<IssueCustomFieldRead> {
          val response = __client.get("issues/${checkedPathSegment(this._id.encodeURLParameter())}/customFields") {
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

      public class IssueCustomFieldIdPath internal constructor(
        private val __client: HttpClient,
        private val _id: String,
        private val _issueCustomFieldId: String,
      ) {
        public val `get`: Get = Get(__client, _id, _issueCustomFieldId)

        public val post: Post = Post(__client, _id, _issueCustomFieldId)

        public class Get internal constructor(
          private val __client: HttpClient,
          private val _id: String,
          private val _issueCustomFieldId: String,
        ) {
          public suspend operator fun invoke(fields: String? = null): IssueCustomFieldRead {
            val response = __client.get("issues/${checkedPathSegment(this._id.encodeURLParameter())}/customFields/${checkedPathSegment(this._issueCustomFieldId.encodeURLParameter())}") {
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
          private val _issueCustomFieldId: String,
        ) {
          public suspend operator fun invoke(
            muteUpdateNotifications: Boolean? = null,
            fields: String? = null,
            body: IssueCustomFieldWrite? = null,
          ): IssueCustomFieldRead {
            val response = __client.post("issues/${checkedPathSegment(this._id.encodeURLParameter())}/customFields/${checkedPathSegment(this._issueCustomFieldId.encodeURLParameter())}") {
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

    public class Links internal constructor(
      private val __client: HttpClient,
      private val _id: String,
    ) {
      public val `get`: Get = Get(__client, _id)

      public fun issueLinkId(issueLinkId: String): IssueLinkIdPath = IssueLinkIdPath(__client, _id, issueLinkId)

      public class Get internal constructor(
        private val __client: HttpClient,
        private val _id: String,
      ) {
        public suspend operator fun invoke(
          fields: String? = null,
          skip: Int? = null,
          top: Int? = null,
        ): List<IssueLink> {
          val response = __client.get("issues/${checkedPathSegment(this._id.encodeURLParameter())}/links") {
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

      public class IssueLinkIdPath internal constructor(
        private val __client: HttpClient,
        private val _id: String,
        private val _issueLinkId: String,
      ) {
        public val `get`: Get = Get(__client, _id, _issueLinkId)

        public val issues: Issues = Issues(__client, _id, _issueLinkId)

        public class Get internal constructor(
          private val __client: HttpClient,
          private val _id: String,
          private val _issueLinkId: String,
        ) {
          public suspend operator fun invoke(fields: String? = null): IssueLink {
            val response = __client.get("issues/${checkedPathSegment(this._id.encodeURLParameter())}/links/${checkedPathSegment(this._issueLinkId.encodeURLParameter())}") {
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

        public class Issues internal constructor(
          private val __client: HttpClient,
          private val _id: String,
          private val _issueLinkId: String,
        ) {
          public val `get`: Get = Get(__client, _id, _issueLinkId)

          public val post: Post = Post(__client, _id, _issueLinkId)

          public fun issueId(issueId: String): IssueIdPath = IssueIdPath(__client, _id, _issueLinkId, issueId)

          public class Get internal constructor(
            private val __client: HttpClient,
            private val _id: String,
            private val _issueLinkId: String,
          ) {
            public suspend operator fun invoke(
              fields: String? = null,
              skip: Int? = null,
              top: Int? = null,
            ): List<IssueRead> {
              val response = __client.get("issues/${checkedPathSegment(this._id.encodeURLParameter())}/links/${checkedPathSegment(this._issueLinkId.encodeURLParameter())}/issues") {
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
            private val _issueLinkId: String,
          ) {
            public suspend operator fun invoke(
              muteUpdateNotifications: Boolean? = null,
              fields: String? = null,
              body: IssueWrite? = null,
            ): IssueRead {
              val response = __client.post("issues/${checkedPathSegment(this._id.encodeURLParameter())}/links/${checkedPathSegment(this._issueLinkId.encodeURLParameter())}/issues") {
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
            private val _issueLinkId: String,
            private val _issueId: String,
          ) {
            public val delete: Delete = Delete(__client, _id, _issueLinkId, _issueId)

            public class Delete internal constructor(
              private val __client: HttpClient,
              private val _id: String,
              private val _issueLinkId: String,
              private val _issueId: String,
            ) {
              public suspend operator fun invoke() {
                val response = __client.delete("issues/${checkedPathSegment(this._id.encodeURLParameter())}/links/${checkedPathSegment(this._issueLinkId.encodeURLParameter())}/issues/${checkedPathSegment(this._issueId.encodeURLParameter())}")
                if (response.status.value != 200) throw ResponseException(response, "")
              }
            }
          }
        }
      }
    }

    public class Project internal constructor(
      private val __client: HttpClient,
      private val _id: String,
    ) {
      public val `get`: Get = Get(__client, _id)

      public val post: Post = Post(__client, _id)

      public class Get internal constructor(
        private val __client: HttpClient,
        private val _id: String,
      ) {
        public suspend operator fun invoke(fields: String? = null): IssueFolderRead.Project {
          val response = __client.get("issues/${checkedPathSegment(this._id.encodeURLParameter())}/project") {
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
        public suspend operator fun invoke(
          muteUpdateNotifications: Boolean? = null,
          fields: String? = null,
          body: IssueFolderWrite.Project? = null,
        ): IssueFolderRead.Project {
          val response = __client.post("issues/${checkedPathSegment(this._id.encodeURLParameter())}/project") {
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

    public class Sprints internal constructor(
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
        ): List<SprintRead> {
          val response = __client.get("issues/${checkedPathSegment(this._id.encodeURLParameter())}/sprints") {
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

    public class Tags internal constructor(
      private val __client: HttpClient,
      private val _id: String,
    ) {
      public val `get`: Get = Get(__client, _id)

      public val post: Post = Post(__client, _id)

      public fun tagId(tagId: String): TagIdPath = TagIdPath(__client, _id, tagId)

      public class Get internal constructor(
        private val __client: HttpClient,
        private val _id: String,
      ) {
        public suspend operator fun invoke(
          fields: String? = null,
          skip: Int? = null,
          top: Int? = null,
        ): List<IssueFolderRead.Tag> {
          val response = __client.get("issues/${checkedPathSegment(this._id.encodeURLParameter())}/tags") {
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
        public suspend operator fun invoke(fields: String? = null, body: IssueFolderWrite.Tag? = null): IssueFolderRead.Tag {
          val response = __client.post("issues/${checkedPathSegment(this._id.encodeURLParameter())}/tags") {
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

      public class TagIdPath internal constructor(
        private val __client: HttpClient,
        private val _id: String,
        private val _tagId: String,
      ) {
        public val delete: Delete = Delete(__client, _id, _tagId)

        public val `get`: Get = Get(__client, _id, _tagId)

        public class Delete internal constructor(
          private val __client: HttpClient,
          private val _id: String,
          private val _tagId: String,
        ) {
          public suspend operator fun invoke() {
            val response = __client.delete("issues/${checkedPathSegment(this._id.encodeURLParameter())}/tags/${checkedPathSegment(this._tagId.encodeURLParameter())}")
            if (response.status.value != 200) throw ResponseException(response, "")
          }
        }

        public class Get internal constructor(
          private val __client: HttpClient,
          private val _id: String,
          private val _tagId: String,
        ) {
          public suspend operator fun invoke(fields: String? = null): IssueFolderRead.Tag {
            val response = __client.get("issues/${checkedPathSegment(this._id.encodeURLParameter())}/tags/${checkedPathSegment(this._tagId.encodeURLParameter())}") {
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

    public class TimeTracking internal constructor(
      private val __client: HttpClient,
      private val _id: String,
    ) {
      public val `get`: Get = Get(__client, _id)

      public val workItems: WorkItems = WorkItems(__client, _id)

      public class Get internal constructor(
        private val __client: HttpClient,
        private val _id: String,
      ) {
        public suspend operator fun invoke(fields: String? = null): IssueTimeTracker {
          val response = __client.get("issues/${checkedPathSegment(this._id.encodeURLParameter())}/timeTracking") {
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

      public class WorkItems internal constructor(
        private val __client: HttpClient,
        private val _id: String,
      ) {
        public val `get`: Get = Get(__client, _id)

        public val post: Post = Post(__client, _id)

        public fun issueWorkItemId(issueWorkItemId: String): IssueWorkItemIdPath = IssueWorkItemIdPath(__client, _id, issueWorkItemId)

        public class Get internal constructor(
          private val __client: HttpClient,
          private val _id: String,
        ) {
          public suspend operator fun invoke(
            fields: String? = null,
            skip: Int? = null,
            top: Int? = null,
          ): List<BaseWorkItemRead.IssueWorkItem> {
            val response = __client.get("issues/${checkedPathSegment(this._id.encodeURLParameter())}/timeTracking/workItems") {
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
          public suspend operator fun invoke(
            muteUpdateNotifications: Boolean? = null,
            fields: String? = null,
            body: BaseWorkItemWrite.IssueWorkItem? = null,
          ): BaseWorkItemRead.IssueWorkItem {
            val response = __client.post("issues/${checkedPathSegment(this._id.encodeURLParameter())}/timeTracking/workItems") {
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

        public class IssueWorkItemIdPath internal constructor(
          private val __client: HttpClient,
          private val _id: String,
          private val _issueWorkItemId: String,
        ) {
          public val delete: Delete = Delete(__client, _id, _issueWorkItemId)

          public val `get`: Get = Get(__client, _id, _issueWorkItemId)

          public val post: Post = Post(__client, _id, _issueWorkItemId)

          public class Delete internal constructor(
            private val __client: HttpClient,
            private val _id: String,
            private val _issueWorkItemId: String,
          ) {
            public suspend operator fun invoke() {
              val response = __client.delete("issues/${checkedPathSegment(this._id.encodeURLParameter())}/timeTracking/workItems/${checkedPathSegment(this._issueWorkItemId.encodeURLParameter())}")
              if (response.status.value != 200) throw ResponseException(response, "")
            }
          }

          public class Get internal constructor(
            private val __client: HttpClient,
            private val _id: String,
            private val _issueWorkItemId: String,
          ) {
            public suspend operator fun invoke(fields: String? = null): BaseWorkItemRead.IssueWorkItem {
              val response = __client.get("issues/${checkedPathSegment(this._id.encodeURLParameter())}/timeTracking/workItems/${checkedPathSegment(this._issueWorkItemId.encodeURLParameter())}") {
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
            private val _issueWorkItemId: String,
          ) {
            public suspend operator fun invoke(
              muteUpdateNotifications: Boolean? = null,
              fields: String? = null,
              body: BaseWorkItemWrite.IssueWorkItem? = null,
            ): BaseWorkItemRead.IssueWorkItem {
              val response = __client.post("issues/${checkedPathSegment(this._id.encodeURLParameter())}/timeTracking/workItems/${checkedPathSegment(this._issueWorkItemId.encodeURLParameter())}") {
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
    }

    public class VcsChanges internal constructor(
      private val __client: HttpClient,
      private val _id: String,
    ) {
      public val `get`: Get = Get(__client, _id)

      public val post: Post = Post(__client, _id)

      public fun vcsChangeId(vcsChangeId: String): VcsChangeIdPath = VcsChangeIdPath(__client, _id, vcsChangeId)

      public class Get internal constructor(
        private val __client: HttpClient,
        private val _id: String,
      ) {
        public suspend operator fun invoke(
          fields: String? = null,
          skip: Int? = null,
          top: Int? = null,
        ): List<VcsChangeRead> {
          val response = __client.get("issues/${checkedPathSegment(this._id.encodeURLParameter())}/vcsChanges") {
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
        public suspend operator fun invoke(
          muteUpdateNotifications: Boolean? = null,
          fields: String? = null,
          body: VcsChangeWrite? = null,
        ): VcsChangeRead {
          val response = __client.post("issues/${checkedPathSegment(this._id.encodeURLParameter())}/vcsChanges") {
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

      public class VcsChangeIdPath internal constructor(
        private val __client: HttpClient,
        private val _id: String,
        private val _vcsChangeId: String,
      ) {
        public val delete: Delete = Delete(__client, _id, _vcsChangeId)

        public val `get`: Get = Get(__client, _id, _vcsChangeId)

        public val post: Post = Post(__client, _id, _vcsChangeId)

        public class Delete internal constructor(
          private val __client: HttpClient,
          private val _id: String,
          private val _vcsChangeId: String,
        ) {
          public suspend operator fun invoke() {
            val response = __client.delete("issues/${checkedPathSegment(this._id.encodeURLParameter())}/vcsChanges/${checkedPathSegment(this._vcsChangeId.encodeURLParameter())}")
            if (response.status.value != 200) throw ResponseException(response, "")
          }
        }

        public class Get internal constructor(
          private val __client: HttpClient,
          private val _id: String,
          private val _vcsChangeId: String,
        ) {
          public suspend operator fun invoke(fields: String? = null): VcsChangeRead {
            val response = __client.get("issues/${checkedPathSegment(this._id.encodeURLParameter())}/vcsChanges/${checkedPathSegment(this._vcsChangeId.encodeURLParameter())}") {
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
          private val _vcsChangeId: String,
        ) {
          public suspend operator fun invoke(
            muteUpdateNotifications: Boolean? = null,
            fields: String? = null,
            body: VcsChangeWrite? = null,
          ): VcsChangeRead {
            val response = __client.post("issues/${checkedPathSegment(this._id.encodeURLParameter())}/vcsChanges/${checkedPathSegment(this._vcsChangeId.encodeURLParameter())}") {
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
  }
}

private fun checkedPathSegment(segment: String): String {
  require(segment.isNotEmpty() && segment != "." && segment != "..") { "Path parameter expands to an empty or dot segment" }
  return segment
}
