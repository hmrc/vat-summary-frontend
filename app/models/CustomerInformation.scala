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

package models

import play.api.libs.functional.syntax._
import play.api.libs.json._

case class CustomerInformation(details: CustomerDetails,
                               businessAddress: Address,
                               emailAddress: Option[Email],
                               isHybridUser: Boolean,
                               customerMigratedToETMPDate: Option[String],
                               hybridToFullMigrationDate: Option[String],
                               partyType: Option[String],
                               sicCode: Option[String],
                               returnPeriod: Option[String],
                               nonStdTaxPeriods: Option[Seq[TaxPeriod]],
                               firstNonNSTPPeriod: Option[TaxPeriod],
                               pendingMandationStatus: Option[String],
                               deregistration: Option[Deregistration],
                               changeIndicators: Option[ChangeIndicators],
                               isMissingTrader: Boolean,
                               hasPendingPpobChanges: Boolean,
                               mandationStatus: String,
                               poaActiveUntil: Option[String] = None) {

  def extractDate: Option[String] = hybridToFullMigrationDate match {
    case Some(_) => hybridToFullMigrationDate
    case _ => customerMigratedToETMPDate
  }

  val partyTypeMessageKey: String = partyType.fold("common.notProvided")(x => s"partyType.$x")

  private val annualEndMonths: Map[String, Int] = Map(
    "YA" -> 12, "YB" -> 1, "YC" -> 2, "YD" -> 3, "YE" -> 4, "YF" -> 5,
    "YG" -> 6, "YH" -> 7, "YI" -> 8, "YJ" -> 9, "YK" -> 10, "YL" -> 11
  )

  val returnPeriodMessageKey: String = returnPeriod match {
    case Some(code @ ("MM" | "MA" | "MB" | "MC"))        => s"returnPeriod.$code"
    case Some(code) if annualEndMonths.contains(code)    => s"month.${annualEndMonths(code)}"
    case Some(_)                                         => "returnPeriod.nonStandard"
    case None                                            => "common.notProvided"
  }

  val returnDatesLabelKey: String =
    if (returnPeriod.exists(annualEndMonths.contains)){
      "vatCertificate.returnDetails.returnDate"
    }
    else {
      "vatCertificate.returnDetails.returnDates"
    }
}

object CustomerInformation {
  implicit val customerInformationReads: Reads[CustomerInformation] = (
    (__ \ "customerDetails").read[CustomerDetails] and
    (__ \ "ppob").read[Address] and
    (__ \ "ppob" \ "contactDetails").readNullable[Email] and
    (__ \\ "isPartialMigration").readNullable[Boolean].map(_.contains(true)) and
    (__ \\ "customerMigratedToETMPDate").readNullable[String] and
    (__ \\ "hybridToFullMigrationDate").readNullable[String] and
    (__ \ "partyType").readNullable[String] and
    (__ \ "primaryMainCode").readNullable[String] and
    (__ \ "returnPeriod" \ "stdReturnPeriod").readNullable[String] and
    (__ \\ "nonStdTaxPeriods").readNullable[Seq[TaxPeriod]] and
    (__ \\ "firstNonNSTPPeriod").readNullable[TaxPeriod] and
    (__ \ "pendingChanges" \ "mandationStatus").readNullable[String] and
    (__ \ "deregistration").readNullable[Deregistration] and
    (__ \ "changeIndicators").readNullable[ChangeIndicators] and
    (__ \ "missingTrader").read[Boolean] and
    (__ \ "changeIndicators" \ "PPOBDetails").readNullable[Boolean].map(_.contains(true)) and
    (__ \ "mandationStatus").read[String] and
    (__ \ "poaActiveUntil").readNullable[String]
  )(CustomerInformation.apply _)
}
