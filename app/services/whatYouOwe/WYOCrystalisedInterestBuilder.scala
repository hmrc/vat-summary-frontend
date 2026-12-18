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
import models.viewModels.CrystallisedInterestViewModel.buildCrystallisedIntViewModel
import models.viewModels.CrystallisedLPP1ViewModel.buildCrystallisedLPP1ViewModel
import models.viewModels.CrystallisedLPP2ViewModel.buildCrystallisedLPP2ViewModel
import services.whatYouOwe.WYOViewModelService.checkForChargeReference

import java.time.LocalDate

object WYOCrystalisedInterestBuilder {

  def buildCrystallisedInterest(payment: PaymentWithPeriod, ddStatus: Boolean, today: LocalDate): Either[String, ChargeDetailsViewModel] =
    checkForChargeReference(payment)(buildCrystallisedIntViewModel(payment, ddStatus, today))

  def buildCrystallisedLPPViewModel(paymentFromFinancialData: PaymentWithPeriod,
                                                      penaltyDetailsForMatchingReference: LPPDetails,
                                                      ddStatus: Boolean,
                                                      currentDate: LocalDate): Either[String, ChargeDetailsViewModel] =
    (penaltyDetailsForMatchingReference.penaltyCategory, paymentFromFinancialData.chargeReference) match {
      case ("LPP1", Some(chargeRef)) =>
        buildCrystallisedLPP1ViewModel(paymentFromFinancialData, chargeRef, penaltyDetailsForMatchingReference, ddStatus, currentDate)
      case ("LPP2", Some(chargeRef)) =>
        buildCrystallisedLPP2ViewModel(paymentFromFinancialData, chargeRef, penaltyDetailsForMatchingReference, ddStatus, currentDate)
      case (_, None) =>
        Left("[WYOViewService][buildCrystallisedLPPViewModel] paymentFromFinancialData was missing any chargeReference")
      case _ =>
        Left("[WYOViewService][buildCrystallisedLPPViewModel] penaltyDetailsForMatchingReference had unexpected penaltyCategory " +
          s"(expected LPP1 or LPP2): ${penaltyDetailsForMatchingReference.penaltyCategory}")
    }

}
