package com.railsakshi.app.data.local.database

import com.railsakshi.app.data.local.entities.PriceRecordEntity
import com.railsakshi.app.domain.model.PriceVerificationStatus

/**
 * Static reference catalog of publicly notified Indian Railways / IRCTC standard catering items.
 * Used strictly as an offline reference with explicit source and effective date metadata.
 * Items absent from this catalog or on dynamic-fare premium trains require printed MRP or
 * official menurates.irctc.co.in verification and otherwise report UNVERIFIED.
 */
object PriceCatalogSeed {
    private const val SOURCE_NAME = "IRCTC Standard Catering Menu Tariff (Static Reference)"
    private const val SOURCE_URL = "https://menurates.irctc.co.in/"
    private const val EFFECTIVE_DATE = "2024-01-01 (Static reference; confirm train category on menurates.irctc.co.in)"

    fun defaultRecords(): List<PriceRecordEntity> = listOf(
        PriceRecordEntity(
            id = "tariff-rail-neer-1000ml",
            productName = "Rail Neer Packaged Drinking Water (1 Litre)",
            normalizedKey = "rail_neer_1l",
            category = "PACKAGED_BEVERAGE",
            unitDescription = "1000 ml sealed bottle",
            applicablePrice = 15.0,
            source = SOURCE_NAME,
            sourceUrl = SOURCE_URL,
            effectiveDate = EFFECTIVE_DATE,
            applicability = "Indian Railways stations and Mail/Express trains",
            verificationStatus = PriceVerificationStatus.VERIFIED_RAILWAY_TARIFF
        ),
        PriceRecordEntity(
            id = "tariff-rail-neer-500ml",
            productName = "Rail Neer Packaged Drinking Water (500 ml)",
            normalizedKey = "rail_neer_500ml",
            category = "PACKAGED_BEVERAGE",
            unitDescription = "500 ml sealed bottle",
            applicablePrice = 10.0,
            source = SOURCE_NAME,
            sourceUrl = SOURCE_URL,
            effectiveDate = EFFECTIVE_DATE,
            applicability = "Indian Railways stations and Mail/Express trains",
            verificationStatus = PriceVerificationStatus.VERIFIED_RAILWAY_TARIFF
        ),
        PriceRecordEntity(
            id = "tariff-standard-tea",
            productName = "Standard Tea (With Tea Bag / Sugar, 150 ml)",
            normalizedKey = "standard_tea",
            category = "PREPARED_BEVERAGE",
            unitDescription = "150 ml cup",
            applicablePrice = 10.0,
            source = SOURCE_NAME,
            sourceUrl = SOURCE_URL,
            effectiveDate = EFFECTIVE_DATE,
            applicability = "Mail/Express non-prepaid trains and static stalls",
            verificationStatus = PriceVerificationStatus.VERIFIED_RAILWAY_TARIFF
        ),
        PriceRecordEntity(
            id = "tariff-standard-coffee",
            productName = "Standard Coffee (150 ml)",
            normalizedKey = "standard_coffee",
            category = "PREPARED_BEVERAGE",
            unitDescription = "150 ml cup",
            applicablePrice = 15.0,
            source = SOURCE_NAME,
            sourceUrl = SOURCE_URL,
            effectiveDate = EFFECTIVE_DATE,
            applicability = "Mail/Express non-prepaid trains and static stalls",
            verificationStatus = PriceVerificationStatus.VERIFIED_RAILWAY_TARIFF
        ),
        PriceRecordEntity(
            id = "tariff-janta-meal",
            productName = "Janta Meal (Economy Meal)",
            normalizedKey = "janta_meal",
            category = "PREPARED_FOOD",
            unitDescription = "1 standard packet (7 puris, dry veg, pickle)",
            applicablePrice = 20.0,
            source = SOURCE_NAME,
            sourceUrl = SOURCE_URL,
            effectiveDate = EFFECTIVE_DATE,
            applicability = "Stations & specified trains",
            verificationStatus = PriceVerificationStatus.VERIFIED_RAILWAY_TARIFF
        ),
        PriceRecordEntity(
            id = "tariff-veg-meal-train",
            productName = "Standard Veg Meal (Train / Onboard)",
            normalizedKey = "veg_meal_train",
            category = "PREPARED_FOOD",
            unitDescription = "Standard casserole meal",
            applicablePrice = 80.0,
            source = SOURCE_NAME,
            sourceUrl = SOURCE_URL,
            effectiveDate = EFFECTIVE_DATE,
            applicability = "Mail/Express trains (post-2019 Railway Board tariff)",
            verificationStatus = PriceVerificationStatus.VERIFIED_RAILWAY_TARIFF
        ),
        PriceRecordEntity(
            id = "tariff-egg-meal-train",
            productName = "Standard Non-Veg Meal (Egg Curry, Train)",
            normalizedKey = "egg_meal_train",
            category = "PREPARED_FOOD",
            unitDescription = "Standard casserole meal with 2 eggs",
            applicablePrice = 90.0,
            source = SOURCE_NAME,
            sourceUrl = SOURCE_URL,
            effectiveDate = EFFECTIVE_DATE,
            applicability = "Mail/Express trains (post-2019 Railway Board tariff)",
            verificationStatus = PriceVerificationStatus.VERIFIED_RAILWAY_TARIFF
        ),
        PriceRecordEntity(
            id = "tariff-chicken-meal-train",
            productName = "Standard Non-Veg Meal (Chicken Curry, Train)",
            normalizedKey = "chicken_meal_train",
            category = "PREPARED_FOOD",
            unitDescription = "Standard casserole meal with chicken curry",
            applicablePrice = 130.0,
            source = SOURCE_NAME,
            sourceUrl = SOURCE_URL,
            effectiveDate = EFFECTIVE_DATE,
            applicability = "Mail/Express trains (post-2019 Railway Board tariff)",
            verificationStatus = PriceVerificationStatus.VERIFIED_RAILWAY_TARIFF
        ),
        PriceRecordEntity(
            id = "tariff-veg-biryani",
            productName = "Veg Biryani (350 gm)",
            normalizedKey = "veg_biryani",
            category = "PREPARED_FOOD",
            unitDescription = "350 gm casserole",
            applicablePrice = 80.0,
            source = SOURCE_NAME,
            sourceUrl = SOURCE_URL,
            effectiveDate = EFFECTIVE_DATE,
            applicability = "Mail/Express trains",
            verificationStatus = PriceVerificationStatus.VERIFIED_RAILWAY_TARIFF
        ),
        PriceRecordEntity(
            id = "tariff-veg-breakfast",
            productName = "Standard Veg Breakfast",
            normalizedKey = "veg_breakfast",
            category = "PREPARED_FOOD",
            unitDescription = "Standard onboard breakfast serving",
            applicablePrice = 40.0,
            source = SOURCE_NAME,
            sourceUrl = SOURCE_URL,
            effectiveDate = EFFECTIVE_DATE,
            applicability = "Mail/Express trains",
            verificationStatus = PriceVerificationStatus.VERIFIED_RAILWAY_TARIFF
        )
    )
}
