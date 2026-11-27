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

case class CrystallisedLPP2ViewModel(numberOfDays: String,
                                     penaltyRate: Double,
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

object CrystallisedLPP2ViewModel {

  def buildCrystallisedLPP2ViewModel(paymentFromFinancialData: PaymentWithPeriod,
                                     chargeReferenceFromFinancialData: String,
                                     penaltyDetailsForMatchingReference: LPPDetails,
                                     ddStatus: Boolean,
                                     today: LocalDate): Either[String, ChargeDetailsViewModel] =
    penaltyDetailsForMatchingReference match {
      case LPPDetails(_, _, _, _, _, _, _, _, Some(daysLPP2), Some(rateLPP2), _, _) =>
        Right(CrystallisedLPP2ViewModel(
          numberOfDays = daysLPP2,
          penaltyRate = rateLPP2,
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
        Left("[CrystallisedLPP2ViewModel][buildCrystallisedLPP2ViewModel] Unable to build model, data did not contain expected details." +
          "\nOne of the following is missing (true if missing): " +
          s"LPP2Days - ${penaltyDetailsForMatchingReference.LPP2Days.isEmpty}, " +
          s"LPP2Percentage - ${penaltyDetailsForMatchingReference.LPP2Percentage.isEmpty}")
    }

  implicit val format: OFormat[CrystallisedLPP2ViewModel] = Json.format[CrystallisedLPP2ViewModel]

}
