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

import models.payments.{ChargeType, PaymentWithPeriod}
import models.penalties.LPPDetails
import play.api.i18n.Messages
import play.api.libs.json.{Json, OFormat}
import views.templates.payments.PaymentMessageHelper

import java.time.LocalDate

case class EstimatedLPP2ViewModel(day: String,
                                  penaltyRate: BigDecimal,
                                  penaltyAmount: BigDecimal,
                                  periodFrom: LocalDate,
                                  periodTo: LocalDate,
                                  chargeType: String,
                                  timeToPay: Boolean,
                                  breathingSpace: Boolean,
                                  directDebitMandateFound: Boolean) extends EstimatedViewModel {

  override val outstandingAmount: BigDecimal = penaltyAmount

  override def description(isAgent: Boolean)(implicit messages: Messages): String = PaymentMessageHelper.getCorrectDescription(
    PaymentMessageHelper.getChargeType(chargeType).principalUserDescription.getOrElse(""),
    PaymentMessageHelper.getChargeType(chargeType).agentDescription.getOrElse(""),
    Some(periodFrom),
    Some(periodTo),
    isAgent
  )
}

object EstimatedLPP2ViewModel {

  def buildEstimatedLPP2ViewModel(paymentFromFinancialData: PaymentWithPeriod,
                                  accruingPenaltyAmountFromFinancialData: BigDecimal,
                                  penaltyDetailsForMatchingReference: LPPDetails,
                                  breathingSpace: Boolean,
                                  ddStatus: Boolean): Either[String, ChargeDetailsViewModel] =
    penaltyDetailsForMatchingReference match {
      case LPPDetails(_, "LPP2", _, _, _, _, _, _, Some(daysLPP2), Some(rateLPP2), _, timeToPay) =>
        Right(EstimatedLPP2ViewModel(
          day = daysLPP2,
          penaltyRate = rateLPP2,
          penaltyAmount = accruingPenaltyAmountFromFinancialData,
          periodFrom = paymentFromFinancialData.periodFrom,
          periodTo = paymentFromFinancialData.periodTo,
          chargeType = ChargeType.penaltyChargeMappingLPP2(paymentFromFinancialData.chargeType).value,
          timeToPay = timeToPay,
          breathingSpace = breathingSpace,
          directDebitMandateFound = ddStatus
        ))
      case _ =>
        Left(s"[EstimatedLPP2ViewModel][buildEstimatedLPP2ViewModel] Unable to build model, data did not contain expected details." +
          s"\nOne of the following is missing (true if missing): " +
          s"LPP2Days - ${penaltyDetailsForMatchingReference.LPP2Days.isEmpty}, " +
          s"LPP2Percentage - ${penaltyDetailsForMatchingReference.LPP2Percentage.isEmpty}")
    }

  implicit val format: OFormat[EstimatedLPP2ViewModel] = Json.format[EstimatedLPP2ViewModel]

}
