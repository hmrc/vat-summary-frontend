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

package services.whatYouOwe

import models.payments.PaymentWithPeriod
import models.penalties.LPPDetails
import models.viewModels.ChargeDetailsViewModel
import models.viewModels.EstimatedInterestViewModel.buildEstimatedInterestViewModel
import models.viewModels.EstimatedLPP1ViewModel.buildEstimatedLPP1ViewModel
import models.viewModels.EstimatedLPP2ViewModel.buildEstimatedLPP2ViewModel
import models.viewModels.LateSubmissionPenaltyViewModel.buildLateSubmissionPenaltyViewModel
import services.whatYouOwe.WYOViewModelService.checkForChargeReference

import java.time.LocalDate

object WYOEstimatedInterestBuilder {

  def buildLspPlusEstimates(charge: PaymentWithPeriod,
                                              ddStatus: Boolean,
                                              currentDate: LocalDate): Either[String, Seq[ChargeDetailsViewModel]] =
    for {
      lateSubmissionPenalty <- buildLateSubmissionPenalty(charge, ddStatus, currentDate)
      maybeEstimatedInterest <- buildEstimatedInterestIfIsAnLpiChargeAccruingInterest(charge, ddStatus)
    } yield Seq(Some(lateSubmissionPenalty), maybeEstimatedInterest).flatten

  private def buildLateSubmissionPenalty(payment: PaymentWithPeriod,
                                                   ddStatus: Boolean,
                                                   currentDate: LocalDate): Either[String, ChargeDetailsViewModel] =
    checkForChargeReference(payment)(buildLateSubmissionPenaltyViewModel(payment, ddStatus, currentDate))

  def buildEstimatedInterestIfIsAnLpiChargeAccruingInterest(payment: PaymentWithPeriod,
                                                                              ddStatus: Boolean): Either[String, Option[ChargeDetailsViewModel]] =
    if (payment.showEstimatedInterest) buildEstimatedInterest(payment, ddStatus).map(Some(_)) else Right(None)

  private def buildEstimatedInterest(payment: PaymentWithPeriod, ddStatus: Boolean): Either[String, ChargeDetailsViewModel] =
    payment.accruingInterestAmount match {
      case Some(interestAmount) =>
        Right(buildEstimatedInterestViewModel(payment, ddStatus, interestAmount))
      case None =>
        Left("[WYOViewService][buildEstimatedInterest] - Missing accrued interest amount")
    }

  def buildEstimatedLPPViewModel(paymentFromFinancialData: PaymentWithPeriod,
                                                   penaltyDetailsForMatchingReference: LPPDetails,
                                                   breathingSpace: Boolean,
                                                   ddStatus: Boolean): Either[String, ChargeDetailsViewModel] =
    (penaltyDetailsForMatchingReference.penaltyCategory, paymentFromFinancialData.accruingPenaltyAmount) match {
      case ("LPP1", Some(accruingPenaltyAmount)) =>
        buildEstimatedLPP1ViewModel(paymentFromFinancialData, accruingPenaltyAmount, penaltyDetailsForMatchingReference, breathingSpace, ddStatus)
      case ("LPP2", Some(accruingPenaltyAmount)) =>
        buildEstimatedLPP2ViewModel(paymentFromFinancialData, accruingPenaltyAmount, penaltyDetailsForMatchingReference, breathingSpace, ddStatus)
      case (_, None) =>
        Left("[WYOViewService][buildEstimatedLPPViewModel] paymentFromFinancialData was missing expected accruingPenaltyAmount")
      case _ =>
        Left("[WYOViewService][buildEstimatedLPPViewModel] penaltyDetailsForMatchingReference had unexpected penaltyCategory " +
          s"(expected LPP1 or LPP2): ${penaltyDetailsForMatchingReference.penaltyCategory}")
    }

}
