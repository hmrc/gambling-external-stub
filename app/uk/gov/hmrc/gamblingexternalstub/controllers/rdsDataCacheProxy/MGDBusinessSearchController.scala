/*
 * Copyright 2026 HM Revenue & Customs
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

package uk.gov.hmrc.gamblingexternalstub.controllers.rdsDataCacheProxy

import play.api.libs.json.Json
import play.api.mvc.{Action, AnyContent, ControllerComponents}
import uk.gov.hmrc.gamblingexternalstub.models.*
import uk.gov.hmrc.play.bootstrap.backend.controller.BackendController

import java.time.LocalDate
import javax.inject.Inject

class MGDBusinessSearchController @Inject() (
                                                      cc: ControllerComponents
                                                    ) extends BackendController(cc) {

  def getMGDBusinessSearch(
                            regime: String,
                            postCode: String,
                            pageNo: Int,
                            pageSize: Int
                          ): Action[AnyContent] = Action { _ =>

    if (!Regime.fromString(regime).contains(Regime.MGD)) {
      BadRequest(
        Json.obj(
          "code"    -> "INVALID_REGIME",
          "message" -> "regime must be mgd"
        )
      )
    } else {
      val postcode = postCode.trim.toUpperCase

      val statusCode = postcode match {
        case "SW1A 5AA" => 400
        case "SW1A 2AA" => 404
        case "SW1A 3AA" => 500
        case "SW1A 1AA" => 200
        case "SW1A 4AA" => 200
        case "G1 1AA"   => 200
        case "G5 8NP"   => 200
        case "S1 1SS"   => 200
        case _          => 404
      }

      statusCode match {

        case 400 =>
          BadRequest(
            Json.obj(
              "code"    -> "INVALID_POSTCODE",
              "message" -> "Invalid Postcode"
            )
          )

        case 404 =>
          NotFound(
            Json.obj(
              "code"    -> "NOT_FOUND",
              "message" -> "No registered businesses found for the given postcode"
            )
          )

        case 500 =>
          InternalServerError(
            Json.obj(
              "code"    -> "UNEXPECTED_ERROR",
              "message" -> "Unexpected error occurred"
            )
          )

        case _ =>
          val recordCount = postcode match {
            case "SW1A 1AA" => 26
            case "SW1A 4AA" => 3
            case "G1 1AA"   => 25
            case "G5 8NP"   => 3
            case "S1 1SS"   => 6
            case _          => 0
          }

          val allRecords = (1 to recordCount).map { i =>
            MGDBusinessSearchItem(
              businessName = Some(s"Business $i"),
              tradingName =
                if (postcode == "SW1A 4AA" || i % 2 == 0)
                  None
                else
                  Some(s"Trading $i"),
              address = Some(s"$i Business Street, $postcode")
            )
          }

          val from = (pageNo - 1) * pageSize
          val page = allRecords.slice(from, from + pageSize)

          Ok(
            Json.toJson(
              MGDBusinessSearch(
                items      = page,
                totalRows  = BigDecimal(recordCount),
                searchDate = Some(LocalDate.now())
              )
            )
          )
      }
    }
  }
}
