package io.burba.betapass

import android.util.Log
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.setCookie
import io.ktor.utils.io.InternalAPI
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

@Serializable
data class GraphQLRequest(
    val query: String,
    val variables: Map<String, JsonElement>
)

@Serializable
data class LoginByEmailResponse(
    val data: LoginByEmailData
)

@Serializable
data class LoginByEmailData(
    val loginByEmail: LoginByEmailResult
)

@Serializable
data class LoginByEmailResult(
    val __typename: String,
    val token: String? = null,
    val message: String? = null
)

@Serializable
data class VerifyResponse(
    val data: VerifyData
)

@Serializable
data class VerifyData(
    val verify: VerifyResult
)

@Serializable
data class VerifyResult(
    val __typename: String,
    val record: ProfileRecord? = null,
    val message: String? = null
)

@Serializable
data class ProfileRecord(
    val id: String,
    val primaryCustomer: CustomerRecord
)

@Serializable
data class CustomerRecord(
    val id: String,
    val firstName: String,
    val lastName: String
)

@Serializable
data class GraphQLResponse(
    val data: Data
)

@Serializable
data class Data(
    val node: Node? = null
)

@Serializable
data class Node(
    val __typename: String,
    val checkInQrCodes: List<CheckInQrCode>? = null
)

@Serializable
data class CheckInQrCode(
    val customer: Customer,
    val code: String
)

@Serializable
data class Customer(
    val id: String,
    val commaName: String
)

data class QrCodeResult(
    val code: String,
    val newSessionId: String?,
    val cookies: Map<String, String> = emptyMap()
)

class UnauthorizedException : Exception("Session expired or invalid")

class TouchstoneClient(private val client: HttpClient) {
    suspend fun loginByEmail(email: String): Pair<String, Map<String, String>> {
        val response: HttpResponse = client.post("https://portal.touchstoneclimbing.com/graphql-public") {
            contentType(ContentType.Application.Json)
            setBody(GraphQLRequest(
                query = """
                    mutation LoginByEmail(${"$"}input: LoginByEmailInput!) {
                      loginByEmail(input: ${"$"}input) {
                        __typename
                        ... on LoginByEmailResult {
                          token
                        }
                        ... on RateLimitProblem {
                          message
                        }
                        ... on ValidationError {
                          fieldErrors {
                            path
                            message
                          }
                        }
                      }
                    }
                """.trimIndent(),
                variables = mapOf(
                    "input" to buildJsonObject {
                        put("email", email)
                        put("remember", true)
                    }
                )
            ))
        }

        val body: LoginByEmailResponse = response.body()
        val token = body.data.loginByEmail.token ?: throw Exception(body.data.loginByEmail.message ?: "Login failed")
        val cookies = response.setCookie().associate { it.name to it.value }
        return token to cookies
    }

    suspend fun verifyCode(token: String, code: String): UserSession {
        val response: HttpResponse = client.post("https://portal.touchstoneclimbing.com/graphql-public") {
            contentType(ContentType.Application.Json)
            setBody(GraphQLRequest(
                query = """
                    mutation verify(${"$"}input: VerifyInput!) {
                      verify(input: ${"$"}input) {
                        __typename
                        ... on VerifyResult {
                          record {
                            id
                            primaryCustomer {
                              id
                              firstName
                              lastName
                            }
                          }
                        }
                        ... on IncorrectCodeProblem {
                          message
                        }
                      }
                    }
                """.trimIndent(),
                variables = mapOf(
                    "input" to buildJsonObject {
                        put("token", token)
                        put("code", code)
                    }
                )
            ))
        }

        val body: VerifyResponse = response.body()
        val profileId = body.data.verify.record?.id ?: throw Exception(body.data.verify.message ?: "Verification failed")
        val cookies = response.setCookie().associate { it.name to it.value }
        val sessionId = cookies["rphq_session"] ?: throw Exception("No session cookie found")

        return UserSession(sessionId, profileId, cookies)
    }

    @OptIn(InternalAPI::class)
    suspend fun fetchQrCode(userSession: UserSession): QrCodeResult {
        val httpResponse = client.post("https://portal.touchstoneclimbing.com/graphql-public") {
            contentType(ContentType.Application.Json)
            header("DNT", "1")
            header("Sec-GPC", "1")
            
            val cookieHeader = userSession.cookies.entries.joinToString("; ") { "${it.key}=${it.value}" }
            if (cookieHeader.isNotBlank()) {
                header("Cookie", cookieHeader)
            } else {
                header("Cookie", "rphq_session=${userSession.sessionId};")
            }

            header("Sec-Fetch-Dest", "empty")
            header("Sec-Fetch-Mode", "cors")
            header("Sec-Fetch-Site", "same-origin")
            header("Priority", "u=0")
            header("TE", "trailers")
            setBody(GraphQLRequest(
                query = """
                    query ProfileQrCodeQuery(${'$'}profileId: ID!) {
                      node(id: ${'$'}profileId) {
                        __typename
                        ... on Profile {
                          checkInQrCodes {
                            customer {
                              id
                              commaName
                            }
                            code
                          }
                        }
                      }
                    }
                """.trimIndent(),
                variables = mapOf("profileId" to JsonPrimitive(userSession.profileId))
            ))
        }
        val response: GraphQLResponse = httpResponse.body()

        val node = response.data.node ?: throw UnauthorizedException()
        val code = node.checkInQrCodes?.firstOrNull()?.code ?: throw Exception("No QR code found")
        val cookies = httpResponse.setCookie().associate { it.name to it.value }
        val newSessionId = cookies["rphq_session"]
        return QrCodeResult(code, newSessionId, cookies)
    }
}
