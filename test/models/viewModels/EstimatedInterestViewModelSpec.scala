/*
 * Copyright 2023 HM Revenue & Customs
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

package models.viewModels

import common.TestModels.{estimatedLPIJson, estimatedLPIModel, payment}
import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpecLike
import play.api.libs.json.Json

import java.time.LocalDate

class EstimatedInterestViewModelSpec extends AnyWordSpecLike with Matchers {

  "The EstimatedInterestViewModel" should {

    "read from JSON" in {
      estimatedLPIJson.as[EstimatedInterestViewModel] shouldBe estimatedLPIModel
    }

    "write to JSON" in {
      Json.toJson(estimatedLPIModel) shouldBe estimatedLPIJson
    }
  }

  "The buildEstimatedIntViewModel function" should {

    "return a EstimatedInterestViewModel" when {

      "accruingInterestAmount is present" in {
        EstimatedInterestViewModel.buildEstimatedInterestViewModel(payment, false, 2) shouldBe
          EstimatedInterestViewModel(
            LocalDate.parse("2019-01-01"),
            LocalDate.parse("2019-02-02"),
            "VAT Return LPI",
            2,
            isPenaltyReformPenaltyLPI = false,
            isNonPenaltyReformPenaltyLPI = false, directDebitMandateFound = false
          )
      }
    }
  }
}
