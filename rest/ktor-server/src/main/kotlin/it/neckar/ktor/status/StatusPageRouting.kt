/*
 * Copyright (C) 2013-2026 Neckar IT GmbH, Mössingen, Germany
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * Linking this library statically or dynamically with other modules is
 * making a combined work based on this library. Thus, the terms and
 * conditions of the GNU General Public License cover the whole combination.
 *
 * As a special exception, the copyright holders of this library give you
 * permission to link this library with independent modules, regardless of
 * the license terms of these independent modules, and to copy and distribute
 * the resulting combined work under terms of your choice, provided that every
 * copy of the combined work is accompanied by a complete copy of the source
 * code of this library.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <http://www.gnu.org/licenses/>.
 */
package it.neckar.ktor.status

import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.engine.defaultExceptionStatusCode
import io.ktor.server.plugins.statuspages.*
import io.ktor.server.request.uri
import io.ktor.server.response.*
import io.ktor.util.cio.ChannelWriteException
import it.neckar.ktor.tracking.currentTraceId
import it.neckar.open.authorization.MissingCapabilityException
import it.neckar.open.authorization.MissingModuleException
import it.neckar.open.exceptions.ApplicationException
import it.neckar.open.exceptions.CauseChain
import it.neckar.open.exceptions.DataIntegrityException
import it.neckar.open.exceptions.PermissionDeniedException
import it.neckar.problem.ApplicationError
import it.neckar.problem.ExpectedApplicationError
import it.neckar.problem.toExpectedProblem
import it.neckar.rest.InvalidQueryParameterException
import org.slf4j.Logger


/**
 * Installs the status pages. The innermost explicit exception of the cause chain decides the answer (ADL 0261): a class
 * [config] or the shared answers register, or an exception of Ktor that `defaultExceptionStatusCode` maps to a 4xx. A chain
 * without an explicit exception answers 500.
 */
fun Application.installStatusPages(logger: Logger, config: ExceptionAnswers.() -> Unit = {}) {
  val answers = ExceptionAnswers().apply {
    answerSharedExceptions(logger)
    config()
  }

  install(StatusPages) {
    exception<Throwable> { call, failure ->
      val decisive = CauseChain.of(failure).exceptions.lastOrNull { answers.answerFor(it) != null || ktorClientErrorStatus(it) != null }
      when (decisive) {
        null -> {
          logger.error("500 Internal Server Error", failure)
          call.respondUnexpectedProblem(HttpStatusCode.InternalServerError, failure)
        }

        else -> when (val answer = answers.answerFor(decisive)) {
          null -> call.answerWithKtorStatus(logger, decisive)
          else -> answer.respond(call, decisive)
        }
      }
    }
  }
}

/**
 * The 4xx `defaultExceptionStatusCode` maps [exception] to. Its 5xx, a timeout, depends on the context like any timeout and makes
 * no exception explicit.
 */
private fun ktorClientErrorStatus(exception: Throwable): HttpStatusCode? {
  return defaultExceptionStatusCode(exception)?.takeIf { it.value in 400..499 }
}

private suspend fun ApplicationCall.answerWithKtorStatus(logger: Logger, decisive: Throwable) {
  val status = requireNotNull(ktorClientErrorStatus(decisive)) { "Ktor maps no 4xx for ${decisive::class.qualifiedName}" }
  logger.warn("${status.value} ${status.description}: [${decisive::class.qualifiedName}]: ${decisive.message}", decisive)
  respondUnexpectedProblem(status, decisive)
}

// Every answer here is an explicit exception: a malformed request, a missing credential, a violated invariant.
@Suppress("Status4xxIsAProtocolError")
private fun ExceptionAnswers.answerSharedExceptions(logger: Logger) {
  exception<it.neckar.open.exceptions.NotFoundException> { call, cause ->
    logger.info("Not found", cause)
    // A 404 is reserved for missing routes and binary endpoints without a target.
    // NotFoundException is legacy: an endpoint answers a missing entity with bad/NotFound.
    call.respondUnexpectedProblem(HttpStatusCode.BadRequest, cause)
  }
  // The body names the missing capability, so the frontend renders which permission the user lacks.
  exception<MissingCapabilityException> { call, cause ->
    logger.info("Missing capability: ${cause.missingCapability}")

    call.respond<ApplicationError>(
      HttpStatusCode.Forbidden,
      ExpectedApplicationError(
        errorCode = MissingCapabilityException.Code,
        fallbackMessage = cause.message,
        attributes = mapOf(MissingCapabilityException.MissingCapabilityAttribute to cause.missingCapability.value),
        traceId = currentTraceId(),
      ),
    )
  }
  // The body names the module no license of the tenant contains, so the frontend names it and the tenant owner.
  exception<MissingModuleException> { call, cause ->
    logger.info("Missing module: ${cause.missingModule}")

    call.respond<ApplicationError>(
      HttpStatusCode.Forbidden,
      ExpectedApplicationError(
        errorCode = MissingModuleException.Code,
        fallbackMessage = cause.message,
        attributes = mapOf(MissingModuleException.MissingModuleAttribute to cause.missingModule.value),
        traceId = currentTraceId(),
      ),
    )
  }
  exception<PermissionDeniedException> { call, cause ->
    logger.info("[${cause::class.qualifiedName}]: ${cause.message}")
    call.respondUnexpectedProblem(HttpStatusCode.Forbidden, cause)
  }

  // Stored data violates a domain invariant. The caller cannot recover; operations investigate the broken document.
  exception<DataIntegrityException> { call, cause ->
    logger.error("DataIntegrityException: ${cause.message}", cause)
    call.respondUnexpectedProblem(HttpStatusCode.InternalServerError, cause)
  }

  // Application exceptions (should be avoided - use [it.neckar.rest.RestResponse.BadResponse] instead!)
  exception<ApplicationException> { call, cause ->
    logger.info("Application Exception: [${cause.errorCode}] ${cause.message}")
    call.respond<ApplicationError>(HttpStatusCode.BadRequest, cause.toExpectedProblem(currentTraceId()))
  }

  // Ktor throws both unwrapped while it parses the request itself: a Content-Type header, a cookie, a form body.
  exception<BadContentTypeFormatException> { call, cause ->
    logger.warn("Bad Content-Type: ${cause.message}")
    call.respondUnexpectedProblem(HttpStatusCode.BadRequest, cause)
  }
  exception<URLDecodeException> { call, cause ->
    logger.warn("Undecodable percent-encoding: ${cause.message}")
    call.respondUnexpectedProblem(HttpStatusCode.BadRequest, cause)
  }

  exception<InvalidQueryParameterException> { call, cause ->
    logger.info("Invalid query parameter: ${cause.message}")
    call.respondUnexpectedProblem(HttpStatusCode.BadRequest, cause)
  }

  // The client went away mid-response — a closed tab on an event stream. Nothing to answer on a
  // dead connection, and a 500 for it buries the failures that are ours.
  exception<ChannelWriteException> { call, _ ->
    logger.debug("Client left while responding to ${call.request.uri}")
  }
}
