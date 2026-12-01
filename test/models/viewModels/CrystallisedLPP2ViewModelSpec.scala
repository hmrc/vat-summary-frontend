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

import common.TestModels._
import models.viewModels.CrystallisedLPP2ViewModel.buildCrystallisedLPP2ViewModel
import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpecLike
import play.api.libs.json.Json
import views.ViewBaseSpec

import java.time.LocalDate

class CrystallisedLPP2ViewModelSpec extends ViewBaseSpec with AnyWordSpecLike with Matchers {

  "The makePaymentRedirect value" should {

    "be a payment handoff URL generated from the model's parameters" in {
      val amountInPence = (crystallisedLPP2Model.leftToPay * 100).toLong
      val chargeTypeEncoded = crystallisedLPP2Model.chargeType.replace(" ", "%20")

      crystallisedLPP2Model.makePaymentRedirect should include(
        s"/make-payment/$amountInPence/${crystallisedLPP2Model.periodTo.getMonthValue}/" +
          s"${crystallisedLPP2Model.periodTo.getYear}/${crystallisedLPP2Model.periodTo}/$chargeTypeEncoded/" +
          s"${crystallisedLPP2Model.dueDate}/${crystallisedLPP2Model.chargeReference}"
      )
    }
  }

  "The CrystallisedLPP2ViewModel" should {

    "read from JSON" when {

      "all fields are populated" in {
        crystallisedLPP2Json.as[CrystallisedLPP2ViewModel] shouldBe crystallisedLPP2Model
      }
    }

    "write to JSON" when {

      "all fields are populated" in {
        Json.toJson(crystallisedLPP2Model) shouldBe crystallisedLPP2Json
      }
    }
  }

  private val ddStatus = true
  private val chargeReference = "XXX000111A"
  private val date = LocalDate.now()

  "buildCrystallisedLPP2ViewModel" should {
    "return a CrystallisedLPP2ViewModel in a Right that contains the combined data that is inserted" when {
      "the penalty has 'LPP2Days' and 'LPP2Percentage' values" in {
        val lpp = LPPDetailsModelMin.copy(LPP2Days = Some("lpp2Days"), LPP2Percentage = Some(4))
        val result = buildCrystallisedLPP2ViewModel(payment, chargeReference, lpp, ddStatus, date)

        result shouldBe Right(CrystallisedLPP2ViewModel(
          numberOfDays = "lpp2Days",
          penaltyRate = 4,
          dueDate = payment.due,
          penaltyAmount = payment.originalAmount,
          amountReceived = payment.clearedAmount.getOrElse(0),
          leftToPay = payment.outstandingAmount,
          periodFrom = payment.periodFrom,
          periodTo = payment.periodTo,
          chargeType = payment.chargeType.value,
          chargeReference = chargeReference,
          isOverdue = payment.isOverdue(date),
          directDebitMandateFound = ddStatus
        ))
      }
    }

    "return a Left with a description of the failure" when {
      "the penalty is missing a 'LPP2Days' value" in {
        val lpp = LPPDetailsModelMin.copy(LPP2Days = None, LPP2Percentage = Some(3))
        val result = buildCrystallisedLPP2ViewModel(payment, chargeReference, lpp, ddStatus, date)

        result shouldBe Left(s"[CrystallisedLPP2ViewModel][buildCrystallisedLPP2ViewModel] Unable to build model, data did not contain expected details." +
          "\nOne of the following is missing (true if missing): LPP2Days - true, LPP2Percentage - false")
      }

      "the penalty is missing a 'LPP2Percentage' value" in {
        val lpp = LPPDetailsModelMin.copy(LPP2Days = Some("some"), LPP2Percentage = None)
        val result = buildCrystallisedLPP2ViewModel(payment, chargeReference, lpp, ddStatus, date)

        result shouldBe Left(s"[CrystallisedLPP2ViewModel][buildCrystallisedLPP2ViewModel] Unable to build model, data did not contain expected details." +
          "\nOne of the following is missing (true if missing): LPP2Days - false, LPP2Percentage - true")
      }

      "the penalty is missing both the 'LPP2Days' and 'LPP2Percentage' values" in {
        val lpp = LPPDetailsModelMin.copy(LPP2Days = None, LPP2Percentage = None)
        val result = buildCrystallisedLPP2ViewModel(payment, chargeReference, lpp, ddStatus, date)

        result shouldBe Left(s"[CrystallisedLPP2ViewModel][buildCrystallisedLPP2ViewModel] Unable to build model, data did not contain expected details." +
          "\nOne of the following is missing (true if missing): LPP2Days - true, LPP2Percentage - true")
      }
    }
  }

}
