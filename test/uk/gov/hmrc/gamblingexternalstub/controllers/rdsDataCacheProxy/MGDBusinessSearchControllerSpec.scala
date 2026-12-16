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

import org.scalatest.freespec.AnyFreeSpec
import org.scalatest.matchers.must.Matchers
import play.api.libs.json.{JsArray, Json}
import play.api.test.FakeRequest
import play.api.test.Helpers.*

class MGDBusinessSearchControllerSpec extends AnyFreeSpec with Matchers {

  private val controller = new MGDBusinessSearchController(stubControllerComponents())

  "getMGDBusinessSearch" - {

    "must return OK for a valid postcode" in {
      val result = controller.getMGDBusinessSearch("mgd", "SW1A 1AA", 1, 10).apply(FakeRequest())

      status(result) mustBe OK
      val json = contentAsJson(result)
      (json \ "totalRows").as[Int] mustBe 26
      (json \ "items").as[JsArray].value.size mustBe 10
    }

    "must return BAD_REQUEST for an invalid regime" in {
      val result = controller.getMGDBusinessSearch("INVALID", "SW1A 1AA", 1, 10).apply(FakeRequest())

      status(result) mustBe BAD_REQUEST
      contentAsJson(result) mustBe Json.obj("code" -> "INVALID_REGIME", "message" -> "regime must be mgd")
    }

    "must return BAD_REQUEST for an unsupported regime" in {
      val result = controller.getMGDBusinessSearch("gbd", "SW1A 1AA", 1, 10).apply(FakeRequest())

      status(result) mustBe BAD_REQUEST
    }

    "must return BAD_REQUEST for an invalid postcode response" in {
      val result = controller.getMGDBusinessSearch("mgd", "SW1A 5AA", 1, 10).apply(FakeRequest())

      status(result) mustBe BAD_REQUEST
      contentAsJson(result) mustBe Json.obj("code" -> "INVALID_POSTCODE", "message" -> "Invalid Postcode")
    }

    "must return OK with empty results when no businesses are found" in {
      val result = controller.getMGDBusinessSearch("mgd", "SW1A 2AA", 1, 10).apply(FakeRequest())
      status(result) mustBe OK
      val json = contentAsJson(result)
      (json \ "items").as[JsArray].value mustBe empty
      (json \ "totalRows").as[Int] mustBe 0
    }

    "must return OK with empty results for an unknown postcode" in {
      val result = controller.getMGDBusinessSearch("mgd", "ZZ1 1ZZ", 1, 10).apply(FakeRequest())
      status(result) mustBe OK

      val json = contentAsJson(result)
      (json \ "items").as[JsArray].value mustBe empty
      (json \ "totalRows").as[Int] mustBe 0
    }

    "must return INTERNAL_SERVER_ERROR for an unexpected error" in {
      val result = controller.getMGDBusinessSearch("mgd", "SW1A 3AA", 1, 10).apply(FakeRequest())

      status(result) mustBe INTERNAL_SERVER_ERROR
      contentAsJson(result) mustBe Json.obj("code" -> "UNEXPECTED_ERROR", "message" -> "Unexpected error occurred")
    }

    "must return the requested page" in {
      val result = controller.getMGDBusinessSearch("mgd", "SW1A 1AA", 2, 10).apply(FakeRequest())

      status(result) mustBe OK

      val json = contentAsJson(result)
      val items = (json \ "items").as[JsArray].value

      items.size mustBe 10
      (json \ "totalRows").as[Int] mustBe 26
      (items.head \ "businessName").as[String] mustBe "Business 11"
    }

    "must return the remaining records on the last page" in {
      val result = controller.getMGDBusinessSearch("mgd", "SW1A 1AA", 3, 10).apply(FakeRequest())

      status(result) mustBe OK

      val json = contentAsJson(result)
      (json \ "items").as[JsArray].value.size mustBe 6
      (json \ "totalRows").as[Int] mustBe 26
    }

    "must return empty items when the requested page exceeds total pages" in {
      val result = controller.getMGDBusinessSearch("mgd", "SW1A 1AA", 4, 10).apply(FakeRequest())

      status(result) mustBe OK

      val json = contentAsJson(result)
      (json \ "items").as[JsArray].value mustBe empty
      (json \ "totalRows").as[Int] mustBe 26
    }

    "must return records without trading names" in {
      val result = controller.getMGDBusinessSearch("mgd", "SW1A 4AA", 1, 10).apply(FakeRequest())

      status(result) mustBe OK

      val json = contentAsJson(result)
      val items = (json \ "items").as[JsArray].value

      items.size mustBe 3
      items.foreach(item => (item \ "tradingName").toOption mustBe None)
    }

    "must return business name, trading name and address" in {
      val result = controller.getMGDBusinessSearch("mgd", "SW1A 1AA", 1, 10).apply(FakeRequest())

      status(result) mustBe OK

      val item = (contentAsJson(result) \ "items").as[JsArray].value.head

      (item \ "businessName").as[String] mustBe "Business 1"
      (item \ "tradingName").as[String] mustBe "Trading 1"
      (item \ "address").as[String] mustBe "1 Business Street, SW1A 1AA"
    }

    "must normalise the postcode" in {
      val result = controller.getMGDBusinessSearch("mgd", " sw1a 1aa ", 1, 10).apply(FakeRequest())

      status(result) mustBe OK
      (contentAsJson(result) \ "totalRows").as[Int] mustBe 26
    }

    "must return 25 records for G1 1AA" in {
      val result = controller.getMGDBusinessSearch("mgd", "G1 1AA", 1, 10).apply(FakeRequest())

      status(result) mustBe OK
      (contentAsJson(result) \ "totalRows").as[Int] mustBe 25
    }

    "must return 3 records for G5 8NP" in {
      val result = controller.getMGDBusinessSearch("mgd", "G5 8NP", 1, 10).apply(FakeRequest())

      status(result) mustBe OK
      (contentAsJson(result) \ "totalRows").as[Int] mustBe 3
    }

    "must return 6 records for S1 1SS" in {
      val result = controller.getMGDBusinessSearch("mgd", "S1 1SS", 1, 10).apply(FakeRequest())

      status(result) mustBe OK
      (contentAsJson(result) \ "totalRows").as[Int] mustBe 6
    }
  }
}
