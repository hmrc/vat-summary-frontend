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

import cats.implicits.toTraverseOps
import models.payments.{Payment, PaymentWithPeriod, VatLateSubmissionPen, VatOverpaymentForRPI}
import models.penalties.{LPPDetails, PenaltyDetails}
import models.viewModels.ChargeDetailsViewModel
import models.viewModels.CrystallisedInterestViewModel.buildCrystallisedIntViewModel
import models.viewModels.CrystallisedLPP1ViewModel.buildCrystallisedLPP1ViewModel
import models.viewModels.CrystallisedLPP2ViewModel.buildCrystallisedLPP2ViewModel
import models.viewModels.EstimatedInterestViewModel.buildEstimatedInterestViewModel
import models.viewModels.EstimatedLPP1ViewModel.buildEstimatedLPP1ViewModel
import models.viewModels.EstimatedLPP2ViewModel.buildEstimatedLPP2ViewModel
import models.viewModels.LateSubmissionPenaltyViewModel.buildLateSubmissionPenaltyViewModel
import models.viewModels.StandardChargeViewModel.buildStandardChargeViewModel
import models.viewModels.VatOverpaymentForRPIViewModel.buildVatOverpaymentForRPIViewModel
import services.DateService
import services.whatYouOwe.WYOCrystalisedInterestBuilder.{buildCrystallisedInterest, buildCrystallisedLPPViewModel}
import services.whatYouOwe.WYOEstimatedInterestBuilder.{buildEstimatedInterestIfIsAnLpiChargeAccruingInterest, buildLspPlusEstimates}
import utils.LoggerUtil

import java.time.LocalDate
import javax.inject.Inject

class WYOViewModelService @Inject()(dateService: DateService) extends LoggerUtil {

  def categoriseChargesIntoVMs(payments: Seq[Payment], penalties: PenaltyDetails,
                               ddStatus: Boolean): Either[String, Seq[ChargeDetailsViewModel]] = {

    val currentDate = dateService.now()
    payments.collect {
      case p: PaymentWithPeriod if p.chargeType.isPenalty =>
        val maybeMatchingPenalty = findDataForPenaltyCharge(p.chargeReference, penalties.LPPDetails)
        buildCrystallisedChargePlusEstimatesIfMatchingPenaltyIsFound(p, maybeMatchingPenalty, ddStatus)
      case p: PaymentWithPeriod if p.chargeType.isLPICharge =>
        buildCrystallisedInterest(p, ddStatus, currentDate).map(Seq(_))
      case p: PaymentWithPeriod if p.chargeType.eq(VatLateSubmissionPen) =>
        buildLspPlusEstimates(p, ddStatus, currentDate)
      case p: PaymentWithPeriod if p.chargeType.eq(VatOverpaymentForRPI) =>
        Right(Seq(buildVatOverpaymentForRPIViewModel(p, ddStatus, currentDate)))
      case p =>
        buildStandardChargePlusEstimates(p, penalties, ddStatus)
    }.sequence.map(_.flatten)
  }

  private def buildCrystallisedChargePlusEstimatesIfMatchingPenaltyIsFound(charge: PaymentWithPeriod,
                                                                           maybeMatchingPenalty: Option[LPPDetails],
                                                                           ddStatus: Boolean): Either[String, Seq[ChargeDetailsViewModel]] =
    maybeMatchingPenalty match {
      case Some(matchingPenalty) =>
        buildCrystallisedChargePlusEstimates(charge, matchingPenalty, ddStatus)
      case None =>
        Left("[WYOViewService][buildCrystallisedChargePlusEstimatesIfMatchingPenaltyIsFound] No matching penalty found for " +
          s"financial charge with reference: ${charge.chargeReference.getOrElse("")} - ${charge.chargeType}")
    }


  private def findDataForPenaltyCharge(chargeReference: Option[String],
                                       penalties: Seq[LPPDetails]): Option[LPPDetails] =
    penalties.find(penalty => {
      penalty.penaltyChargeReference == chargeReference
    })

  private def findDataForEstimatedPenaltyCharge(chargeReference: Option[String],
                                                penaltyType: Option[String],
                                                penalties: Seq[LPPDetails]): Option[LPPDetails] =
    penalties.find(penalty => {
      penalty.principalChargeReference == chargeReference.getOrElse("") && penaltyType.getOrElse("") == penalty.penaltyCategory
    })

  private[services] def buildCrystallisedChargePlusEstimates(charge: PaymentWithPeriod,
                                                             matchingPenalty: LPPDetails,
                                                             ddStatus: Boolean): Either[String, Seq[ChargeDetailsViewModel]] =
    for {
      crystallisedLPPViewModel <- buildCrystallisedLPPViewModel(charge, matchingPenalty, ddStatus)
      maybeEstimatedInterest <- buildEstimatedInterestIfIsAnLpiChargeAccruingInterest(charge, ddStatus)
    } yield Seq(Some(crystallisedLPPViewModel), maybeEstimatedInterest).flatten

  private[services] def buildStandardChargePlusEstimates(charge: Payment,
                                                         penalties: PenaltyDetails,
                                                         ddStatus: Boolean): Either[String, Seq[ChargeDetailsViewModel]] = {
    val baseChargeVM: Option[ChargeDetailsViewModel] =
      buildStandardChargeViewModel(charge, ddStatus, dateService.now())

    val (estimatedInterest, estimatedPenalty) = charge match {
      case paymentWithPeriod: PaymentWithPeriod =>
        val maybeEstimatedLppViewModel: Either[String, Option[ChargeDetailsViewModel]] =
          buildEstimatedPenaltyIfIsAnAccruingLpp1orLpp2(paymentWithPeriod, penalties, penalties.breathingSpace, ddStatus)
        val maybeEstimatedInterestViewModel: Either[String, Option[ChargeDetailsViewModel]] = {
          buildEstimatedInterestIfIsAnLpiChargeAccruingInterest(paymentWithPeriod, ddStatus)
        }
        (maybeEstimatedInterestViewModel, maybeEstimatedLppViewModel)
      case _ =>
        (Right(None), Right(None))
    }

    for {
      estimatedInterestVM <- estimatedInterest
      estimatedPenaltyVM <- estimatedPenalty
    } yield Seq(baseChargeVM, estimatedInterestVM, estimatedPenaltyVM).flatten
  }

  private[services] def buildEstimatedPenaltyIfIsAnAccruingLpp1orLpp2(paymentFromFinancialData: PaymentWithPeriod,
                                                                      penalties: PenaltyDetails,
                                                                      breathingSpace: Boolean,
                                                                      ddStatus: Boolean): Either[String, Option[ChargeDetailsViewModel]] =
    if (paymentFromFinancialData.showEstimatedPenalty) {
      val penaltyDetailsForMatchingReference: Option[LPPDetails] =
        findDataForEstimatedPenaltyCharge(paymentFromFinancialData.chargeReference, paymentFromFinancialData.penaltyType, penalties.LPPDetails)
      penaltyDetailsForMatchingReference match {
        case None =>
          Left("[WYOViewService][buildEstimatedPenaltyIfIsAnAccruingLpp1orLpp2] Unable to find a penalty with a " +
            "matching principalChargeReference and charge type to the financial payment's: " +
            s"${paymentFromFinancialData.chargeReference} - ${paymentFromFinancialData.chargeType}")
        case Some(matchingPenalty) =>
          buildEstimatedLPPViewModel(paymentFromFinancialData, matchingPenalty, breathingSpace, ddStatus).map(Some(_))
      }
    } else {
      Right(None)
    }

}

object WYOViewModelService {

  def checkForChargeReference(payment: PaymentWithPeriod)
                             (viewModelBuilder: String => ChargeDetailsViewModel): Either[String, ChargeDetailsViewModel] =
    payment.chargeReference match {
      case Some(chargeRef) =>
        Right(viewModelBuilder(chargeRef))
      case None =>
        Left("[WYOViewService][checkForChargeReference] - Missing charge reference")
    }

}
