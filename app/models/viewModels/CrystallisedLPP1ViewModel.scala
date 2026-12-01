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

import models.payments.PaymentWithPeriod
import models.penalties.LPPDetails
import play.api.i18n.Messages
import play.api.libs.json.{Json, OFormat}
import views.templates.payments.PaymentMessageHelper

import java.time.LocalDate

case class CrystallisedLPP1ViewModel(numberOfDays: String,
                                     part1Days: String,
                                     part2Days: Option[String],
                                     part1PenaltyRate: Double,
                                     part2PenaltyRate: Option[Double],
                                     part1UnpaidVAT: BigDecimal,
                                     part2UnpaidVAT: Option[BigDecimal],
                                     dueDate: LocalDate,
                                     penaltyAmount: BigDecimal,
                                     amountReceived: BigDecimal,
                                     leftToPay: BigDecimal,
                                     periodFrom: LocalDate,
                                     periodTo: LocalDate,
                                     chargeType: String,
                                     chargeReference: String,
                                     isOverdue: Boolean,
                                     directDebitMandateFound: Boolean) extends CrystallisedViewModel {

  override val outstandingAmount: BigDecimal = leftToPay

  override def description(isAgent: Boolean)(implicit messages: Messages): String =
    PaymentMessageHelper.getCorrectDescription(
      PaymentMessageHelper.getChargeType(chargeType).principalUserDescription.getOrElse(""),
      PaymentMessageHelper.getChargeType(chargeType).agentDescription.getOrElse(""),
      Some(periodFrom),
      Some(periodTo),
      isAgent)

  val makePaymentRedirect: String = controllers.routes.MakePaymentController.makePayment(
    amountInPence = (leftToPay * 100).toLong,
    taxPeriodMonth = periodTo.getMonthValue,
    taxPeriodYear = periodTo.getYear,
    vatPeriodEnding = periodTo.toString,
    chargeType = chargeType,
    dueDate = dueDate.toString,
    chargeReference = chargeReference
  ).url
}

object CrystallisedLPP1ViewModel {

  def buildCrystallisedLPP1ViewModel(paymentFromFinancialData: PaymentWithPeriod,
                                     chargeReferenceFromFinancialData: String,
                                     penaltyDetailsForMatchingReference: LPPDetails,
                                     ddStatus: Boolean,
                                     today: LocalDate): Either[String, ChargeDetailsViewModel] =
    penaltyDetailsForMatchingReference match {
      case LPPDetails(_, _, Some(calcAmountLR), Some(daysLR), Some(rateLR), calcAmountHR, daysHR, rateHR, _, _, _, _) =>
        val numOfDays = (calcAmountHR, daysHR) match {
          case (Some(_), Some(days)) => days
          case _ => daysLR
        }
        Right(CrystallisedLPP1ViewModel(
          numberOfDays = numOfDays,
          part1Days = daysLR,
          part2Days = daysHR,
          part1PenaltyRate = rateLR,
          part2PenaltyRate = rateHR,
          part1UnpaidVAT = calcAmountLR,
          part2UnpaidVAT = calcAmountHR,
          dueDate = paymentFromFinancialData.due,
          penaltyAmount = paymentFromFinancialData.originalAmount,
          amountReceived = paymentFromFinancialData.clearedAmount.getOrElse(0),
          leftToPay = paymentFromFinancialData.outstandingAmount,
          periodFrom = paymentFromFinancialData.periodFrom,
          periodTo = paymentFromFinancialData.periodTo,
          chargeType = paymentFromFinancialData.chargeType.value,
          chargeReference = chargeReferenceFromFinancialData,
          isOverdue = paymentFromFinancialData.isOverdue(today),
          directDebitMandateFound = ddStatus
        ))
      case _ =>
        Left(s"[CrystallisedLPP1ViewModel][buildCrystallisedLPP1ViewModel] Unable to build model, data did not contain expected details." +
          s"\nOne of the following is missing (true if missing): " +
          s"LPP1LRCalculationAmount - ${penaltyDetailsForMatchingReference.LPP1LRCalculationAmount.isEmpty}, " +
          s"LPP1LRDays - ${penaltyDetailsForMatchingReference.LPP1LRDays.isEmpty}, " +
          s"LPP1LRPercentage - ${penaltyDetailsForMatchingReference.LPP1LRPercentage.isEmpty}")
    }

  implicit val format: OFormat[CrystallisedLPP1ViewModel] = Json.format[CrystallisedLPP1ViewModel]

}
