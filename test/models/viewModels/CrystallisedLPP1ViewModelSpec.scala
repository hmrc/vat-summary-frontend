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
import models.payments.VatReturn1stLPP
import models.viewModels.CrystallisedLPP1ViewModel.buildCrystallisedLPP1ViewModel
import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpecLike
import play.api.libs.json.Json
import views.ViewBaseSpec

import java.time.LocalDate

class CrystallisedLPP1ViewModelSpec extends ViewBaseSpec with AnyWordSpecLike with Matchers {

  "The makePaymentRedirect value" should {

    "be a payment handoff URL generated from the model's parameters" in {
      val amountInPence = (crystallisedLPP1Model.leftToPay * 100).toLong
      val chargeTypeEncoded = crystallisedLPP1Model.chargeType.replace(" ", "%20")

      crystallisedLPP1Model.makePaymentRedirect should include(
        s"/make-payment/$amountInPence/${crystallisedLPP1Model.periodTo.getMonthValue}/" +
          s"${crystallisedLPP1Model.periodTo.getYear}/${crystallisedLPP1Model.periodTo}/$chargeTypeEncoded/" +
          s"${crystallisedLPP1Model.dueDate}/${crystallisedLPP1Model.chargeReference}"
      )
    }
  }

  "The CrystallisedLPP1ViewModel" should {

    "read from JSON" when {

      "all fields are populated" in {
        crystallisedLPP1JsonMax.as[CrystallisedLPP1ViewModel] shouldBe crystallisedLPP1Model
      }

      "optional fields are missing" in {
        crystallisedLPP1JsonMin.as[CrystallisedLPP1ViewModel] shouldBe crystallisedLPP1ModelMin
      }
    }

    "write to JSON" when {

      "all fields are populated" in {
        Json.toJson(crystallisedLPP1Model) shouldBe crystallisedLPP1JsonMax
      }

      "optional fields are missing" in {
        Json.toJson(crystallisedLPP1ModelMin) shouldBe crystallisedLPP1JsonMin
      }
    }
  }

  private val ddStatus = true
  private val chargeReference = "XXX000111A"
  private val date = LocalDate.now()

  "buildCrystallisedLPP1ViewModel" should {
    "return a CrystallisedLPP1ViewModel in a Right that contains the combined data that is inserted when " +
      "the penalty has 'LPP1LRCalculationAmount', 'LPP1LRDays' and 'LPP1LRPercentage' values, and" should {
      "populate the numberOfDays with the 'LPP1HRDays' value when both the 'LPP1HRCalculationAmount' and 'LPP1HRDays' values are present" in {
        val lpp = LPPDetailsModelMin.copy(
          LPP1LRCalculationAmount = Some(200),
          LPP1LRDays = Some("3"),
          LPP1LRPercentage = Some(4),
          LPP1HRCalculationAmount = Some(500),
          LPP1HRDays = Some("6"),
          LPP1HRPercentage = Some(8),
        )
        val result = buildCrystallisedLPP1ViewModel(payment, chargeReference, lpp, ddStatus, date)

        result shouldBe Right(CrystallisedLPP1ViewModel(
          numberOfDays = "6",
          part1Days = "3",
          part2Days = Some("6"),
          part1PenaltyRate = 4,
          part2PenaltyRate = Some(8),
          part1UnpaidVAT = 200,
          part2UnpaidVAT = Some(500),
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

      "populate the numberOfDays with the 'LPP1LRDays' value" when {
        "the 'LPP1HRCalculationAmount' value is not present" in {
          val lpp = LPPDetailsModelMin.copy(
            LPP1LRCalculationAmount = Some(200),
            LPP1LRDays = Some("3"),
            LPP1LRPercentage = Some(4),
            LPP1HRCalculationAmount = None,
            LPP1HRDays = Some("6"),
            LPP1HRPercentage = Some(8),
          )
          val result = buildCrystallisedLPP1ViewModel(payment, chargeReference, lpp, ddStatus, date)

          result shouldBe Right(CrystallisedLPP1ViewModel(
            numberOfDays = "3",
            part1Days = "3",
            part2Days = Some("6"),
            part1PenaltyRate = 4,
            part2PenaltyRate = Some(8),
            part1UnpaidVAT = 200,
            part2UnpaidVAT = None,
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

        "the 'LPP1HRDays' value is not are present" in {
          val lpp = LPPDetailsModelMin.copy(
            LPP1LRCalculationAmount = Some(200),
            LPP1LRDays = Some("3"),
            LPP1LRPercentage = Some(4),
            LPP1HRCalculationAmount = Some(500),
            LPP1HRDays = None,
            LPP1HRPercentage = Some(8),
          )
          val result = buildCrystallisedLPP1ViewModel(payment, chargeReference, lpp, ddStatus, date)

          result shouldBe Right(CrystallisedLPP1ViewModel(
            numberOfDays = "3",
            part1Days = "3",
            part2Days = None,
            part1PenaltyRate = 4,
            part2PenaltyRate = Some(8),
            part1UnpaidVAT = 200,
            part2UnpaidVAT = Some(500),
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
    }

    "return a Left with a description of the failure" when {
      "the penalty is missing a 'LPP1LRCalculationAmount' value" in {
        val lpp = LPPDetailsModelMin.copy(
          LPP1LRCalculationAmount = None,
          LPP1LRDays = Some("3"),
          LPP1LRPercentage = Some(4),
          LPP1HRCalculationAmount = Some(500),
          LPP1HRDays = Some("6"),
          LPP1HRPercentage = Some(8),
        )
        val result = buildCrystallisedLPP1ViewModel(payment, chargeReference, lpp, ddStatus, date)

        result shouldBe Left(s"[CrystallisedLPP1ViewModel][buildCrystallisedLPP1ViewModel] Unable to build model, data did not contain expected details." +
          "\nOne of the following is missing (true if missing): LPP1LRCalculationAmount - true, LPP1LRDays - false, LPP1LRPercentage - false")
      }

      "the penalty is missing a 'LPP1LRDays' value" in {
        val lpp = LPPDetailsModelMin.copy(
          LPP1LRCalculationAmount = Some(200),
          LPP1LRDays = None,
          LPP1LRPercentage = Some(4),
          LPP1HRCalculationAmount = Some(500),
          LPP1HRDays = Some("6"),
          LPP1HRPercentage = Some(8),
        )
        val result = buildCrystallisedLPP1ViewModel(payment, chargeReference, lpp, ddStatus, date)

        result shouldBe Left(s"[CrystallisedLPP1ViewModel][buildCrystallisedLPP1ViewModel] Unable to build model, data did not contain expected details." +
          "\nOne of the following is missing (true if missing): LPP1LRCalculationAmount - false, LPP1LRDays - true, LPP1LRPercentage - false")
      }

      "the penalty is missing a 'LPP1LRPercentage' value" in {
        val lpp = LPPDetailsModelMin.copy(
          LPP1LRCalculationAmount = Some(200),
          LPP1LRDays = Some("3"),
          LPP1LRPercentage = None,
          LPP1HRCalculationAmount = Some(500),
          LPP1HRDays = Some("6"),
          LPP1HRPercentage = Some(8),
        )
        val result = buildCrystallisedLPP1ViewModel(payment, chargeReference, lpp, ddStatus, date)

        result shouldBe Left(s"[CrystallisedLPP1ViewModel][buildCrystallisedLPP1ViewModel] Unable to build model, data did not contain expected details." +
          "\nOne of the following is missing (true if missing): LPP1LRCalculationAmount - false, LPP1LRDays - false, LPP1LRPercentage - true")
      }

      "the penalty is missing the 'LPP1LRCalculationAmount', 'LPP1LRDays' and 'LPP1LRPercentage' values" in {
        val lpp = LPPDetailsModelMin.copy(
          LPP1LRCalculationAmount = None,
          LPP1LRDays = None,
          LPP1LRPercentage = None,
          LPP1HRCalculationAmount = Some(500),
          LPP1HRDays = Some("6"),
          LPP1HRPercentage = Some(8),
        )
        val result = buildCrystallisedLPP1ViewModel(payment, chargeReference, lpp, ddStatus, date)

        result shouldBe Left(s"[CrystallisedLPP1ViewModel][buildCrystallisedLPP1ViewModel] Unable to build model, data did not contain expected details." +
          "\nOne of the following is missing (true if missing): LPP1LRCalculationAmount - true, LPP1LRDays - true, LPP1LRPercentage - true")
      }
    }
  }

}
