package com.example.data

import com.example.R
import com.example.model.CropGuide
import com.example.model.CropStageTask
import com.example.model.FertilizerStageDose
import com.example.model.Season
import com.example.model.SeedTreatmentGuide
import com.example.model.SprayScheduleItem
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object KharifCropData {
    val crops: List<CropGuide> = listOf(
        CropGuide(
            id = "soybean",
            name = "Soybean",
            localName = "Soya / Bhat",
            season = Season.KHARIF,
            durationDays = 100,
            logoResId = R.drawable.img_crop_soybean,
            recommendedVarieties = "JS-335, KDS-726 (Phule Sangam), MAUS-71",
            sowingWindow = "15 Jun – 15 Jul 2027",
            defaultSowingYear = 2027,
            defaultSowingMonthZeroBased = Calendar.JUNE,
            defaultSowingDay = 25,
            seedRatePerAcre = "28 – 30 kg / acre",
            spacing = "45 cm × 5–7 cm (3–4 cm depth)",
            sowingPrecautions = listOf(
                "Wait for 75–100 mm cumulative monsoon rainfall before sowing so soil moisture reaches 15–20 cm depth.",
                "Never sow deeper than 4 cm; deep placement causes poor emergence and crusting failure.",
                "Maintain ridge-and-furrow or Broad Bed Furrow (BBF) layout to drain excess monsoon water.",
                "Avoid sowing in dry dust or waterlogged heavy black clay."
            ),
            seedTreatment = SeedTreatmentGuide(
                id = "soybean_seed",
                chemicalTreatment = "Carboxin 37.5% + Thiram 37.5% (3 g/kg seed) OR Azoxystrobin + Thiophanate Methyl (2 ml/kg) against root rot & collar rot.",
                bioTreatment = "Rhizobium japonicum (200 g) + PSB culture (200 g) per 10 kg seed with jaggery slurry 2 hours before sowing.",
                precautions = listOf(
                    "Apply chemical fungicide first, dry in shade for 30 mins, then coat with Rhizobium + PSB.",
                    "Do NOT expose Rhizobium-treated seed to direct sunlight.",
                    "Handle treated seed with rubber gloves; sow within 6 hours of bio-coating."
                )
            ),
            npkRatioPerAcre = "12 : 32 : 16 kg NPK + 10 kg Sulphur / acre",
            fertilizerSchedule = listOf(
                FertilizerStageDose(
                    id = "soy_fert_1",
                    timingLabel = "Basal Dose (At Sowing)",
                    dayOffset = 0,
                    nutrients = "DAP 65 kg + MOP 25 kg + Urea 10 kg per acre placed 5 cm below seed.",
                    micronutrients = "Bentonite Sulphur 10 kg/acre + Zinc Sulphate 8 kg/acre.",
                    precaution = "Never mix DAP directly with Rhizobium-treated seed in the same seed drill chute."
                ),
                FertilizerStageDose(
                    id = "soy_fert_2",
                    timingLabel = "Pre-Flowering Booster",
                    dayOffset = 32,
                    nutrients = "Water-soluble NPK 19:19:19 @ 1 kg in 200 L water foliar spray.",
                    micronutrients = "Chelated Iron (Fe-EDTA) 0.5% if upper leaves show interveinal yellowing.",
                    precaution = "Ensure adequate soil moisture; skip granular urea if vegetative growth is already lush."
                ),
                FertilizerStageDose(
                    id = "soy_fert_3",
                    timingLabel = "Pod Filling Potassium Boost",
                    dayOffset = 58,
                    nutrients = "NPK 0:0:50 (Sulphate of Potash) @ 1 kg/200 L water foliar spray.",
                    micronutrients = "Boron 20% @ 100 g/acre for better pod setting and grain weight.",
                    precaution = "Spray only during cool morning or late afternoon hours."
                )
            ),
            stages = listOf(
                CropStageTask(
                    id = "soy_st_1",
                    dayStart = 0,
                    dayEnd = 10,
                    stageName = "Sowing & Germination",
                    summary = "Uniform seed emergence and damping-off protection",
                    dailyActions = listOf(
                        "Day 0: Complete sowing on BBF ridges after pre-emergence herbicide Pendimethalin 30% EC @ 1.3 L/acre within 48 hrs.",
                        "Day 4–7: Inspect germination count per meter row; gap-fill immediately if emergence < 80%.",
                        "Day 8–10: Check stem base for girdle beetle or seedling blight lesions."
                    ),
                    precautions = listOf(
                        "Do not allow rainwater stagnation in furrows for more than 6 hours.",
                        "Pre-emergence herbicide needs moist top soil; avoid applying on dry clods."
                    ),
                    irrigationTip = "Monsoon-fed; drain excess water promptly if heavy downpour occurs."
                ),
                CropStageTask(
                    id = "soy_st_2",
                    dayStart = 11,
                    dayEnd = 35,
                    stageName = "Vegetative & Branching",
                    summary = "Root nodulation, weed control, and early defoliator watch",
                    dailyActions = listOf(
                        "Day 15–20: Perform first inter-cultivation (hoeing) and hand weeding to keep field weed-free.",
                        "Day 22–28: Check root nodules—healthy nodules are pink inside; pale nodules indicate N-fixation stress.",
                        "Day 30–35: Monitor lower leaves for stem fly, tobacco caterpillar, and yellow mosaic virus (YMV) plants."
                    ),
                    precautions = listOf(
                        "Rogue out and bury YMV-infected yellow stunted plants immediately to stop whitefly spread.",
                        "Avoid post-emergence herbicide application during noon heat."
                    ),
                    irrigationTip = "Provide protective irrigation if a dry spell exceeds 12 consecutive days."
                ),
                CropStageTask(
                    id = "soy_st_3",
                    dayStart = 36,
                    dayEnd = 60,
                    stageName = "Flowering & Pod Initiation",
                    summary = "Critical moisture & flower retention phase",
                    dailyActions = listOf(
                        "Day 38–45: Install 5 pheromone traps/acre for Spodoptera & Helicoverpa monitoring.",
                        "Day 48–55: Inspect flowers and young pods for pod borer and Bihar hairy caterpillar.",
                        "Day 56–60: Check lower canopy for rust pustules or anthracnose spots."
                    ),
                    precautions = listOf(
                        "Never let soil crack during flowering; moisture stress drops 40% of flowers.",
                        "Avoid broad-spectrum synthetic pyrethroids early so natural predators survive."
                    ),
                    irrigationTip = "Critical stage: give 1 life-saving irrigation if rain pauses > 10 days."
                ),
                CropStageTask(
                    id = "soy_st_4",
                    dayStart = 61,
                    dayEnd = 100,
                    stageName = "Pod Filling & Harvest Maturity",
                    summary = "Seed plumpness, rust prevention, and shatter-free harvest",
                    dailyActions = listOf(
                        "Day 62–75: Protect green pods from green stink bug and pod borer.",
                        "Day 80–90: Watch leaves turning golden yellow; stop all irrigation by Day 85.",
                        "Day 95–100: Harvest when 90% pods turn brown-straw and seed rattles inside."
                    ),
                    precautions = listOf(
                        "Harvest early morning when dew is light to avoid pod shattering.",
                        "Dry harvested bundles on tarpaulin to 10–12% seed moisture before threshing."
                    ),
                    irrigationTip = "Give final light irrigation around Day 65–70 if dry; withhold after Day 82."
                )
            ),
            spraySchedule = listOf(
                SprayScheduleItem(
                    id = "soy_sp_1",
                    dayOffset = 18,
                    dayRangeLabel = "Day 16–20",
                    stageLabel = "Early Vegetative",
                    targetPestOrDisease = "Broadleaf & Grass Weeds + Stem Fly",
                    spraySolution = "Imazethapyr 10% SL (400 ml/acre) OR Thiamethoxam 12.6% + Lambda-Cyhalothrin 9.5% ZC (80 ml/acre in 200 L water).",
                    sprayType = "Insecticide / Weed",
                    precaution = "Never tank-mix post-emergence herbicide with insecticide; keep 5 days gap between them."
                ),
                SprayScheduleItem(
                    id = "soy_sp_2",
                    dayOffset = 35,
                    dayRangeLabel = "Day 33–38",
                    stageLabel = "Pre-Flowering",
                    targetPestOrDisease = "Girdle Beetle, Whitefly (YMV Vector) & Defoliators",
                    spraySolution = "Chlorantraniliprole 18.5% SC (60 ml/acre) + Neem Oil 1500 ppm (3 ml/L water).",
                    sprayType = "Insecticide",
                    precaution = "Spray in calm evening hours to protect honeybees at early bloom."
                ),
                SprayScheduleItem(
                    id = "soy_sp_3",
                    dayOffset = 52,
                    dayRangeLabel = "Day 50–55",
                    stageLabel = "Pod Initiation",
                    targetPestOrDisease = "Pod Borer, Anthracnose & Soybean Rust",
                    spraySolution = "Emamectin Benzoate 5% SG (80 g/acre) + Tebuconazole 25.9% EC (250 ml/acre) in 200 L water.",
                    sprayType = "Fungicide + Insecticide",
                    precaution = "Ensure thorough coverage on underside of leaves; do not spray before expected rain within 4 hours."
                ),
                SprayScheduleItem(
                    id = "soy_sp_4",
                    dayOffset = 68,
                    dayRangeLabel = "Day 65–72",
                    stageLabel = "Pod Filling",
                    targetPestOrDisease = "Pod Sucking Bug & Grain Plumpness",
                    spraySolution = "NPK 0:0:50 (1 kg/acre) + Azoxystrobin 11% + Tebuconazole 18.3% SC (200 ml/acre) if fungal spots persist.",
                    sprayType = "Foliar Nutrient",
                    precaution = "Observe 21-day pre-harvest interval before harvesting."
                )
            )
        ),
        CropGuide(
            id = "cotton",
            name = "Cotton",
            localName = "Kapas / Rui",
            season = Season.KHARIF,
            durationDays = 165,
            logoResId = R.drawable.img_crop_cotton,
            recommendedVarieties = "BG-II Hybrids, Ajit-155, Rashi-659, Suraj",
            sowingWindow = "01 Jun – 10 Jul 2027",
            defaultSowingYear = 2027,
            defaultSowingMonthZeroBased = Calendar.JUNE,
            defaultSowingDay = 15,
            seedRatePerAcre = "900 g – 1.2 kg (2 packets) / acre",
            spacing = "90–120 cm × 45–60 cm",
            sowingPrecautions = listOf(
                "Sow non-Bt refuge border rows around the Bt cotton plot as mandated to delay bollworm resistance.",
                "Avoid sowing on poorly drained fields; cotton roots suffer severely from water stagnation.",
                "Dibbling 1–2 seeds per hill at 3–4 cm depth ensures uniform stand."
            ),
            seedTreatment = SeedTreatmentGuide(
                id = "cotton_seed",
                chemicalTreatment = "Most Bt packets come pre-treated with Imidacloprid 70% WS; if untreated, treat with Imidacloprid (5 g/kg) + Carbendazim (2 g/kg).",
                bioTreatment = "Azotobacter (250 g) + PSB (250 g) soil drench or root-zone application at Day 10.",
                precautions = listOf(
                    "Do not rub or wash off factory red/pink seed coating.",
                    "Keep treated packets away from children and livestock feed."
                )
            ),
            npkRatioPerAcre = "48 : 24 : 24 kg NPK + 10 kg MgSO4 / acre",
            fertilizerSchedule = listOf(
                FertilizerStageDose(
                    id = "cot_fert_1",
                    timingLabel = "Basal Dose (Day 0–10)",
                    dayOffset = 5,
                    nutrients = "DAP 50 kg + MOP 20 kg + Urea 15 kg per acre.",
                    micronutrients = "Magnesium Sulphate 10 kg + Zinc Sulphate 10 kg / acre.",
                    precaution = "Ring-place fertilizer 5–7 cm away from seed hills to prevent scorching."
                ),
                FertilizerStageDose(
                    id = "cot_fert_2",
                    timingLabel = "Square Formation (Day 30–35)",
                    dayOffset = 32,
                    nutrients = "Urea 35 kg + MOP 15 kg per acre.",
                    micronutrients = "Foliar spray 2% Urea + 1% MgSO4 if older leaves redden.",
                    precaution = "Apply only after weeding and when soil has sufficient moisture."
                ),
                FertilizerStageDose(
                    id = "cot_fert_3",
                    timingLabel = "Flowering & Boll Load (Day 60–65)",
                    dayOffset = 62,
                    nutrients = "Urea 35 kg + MOP 15 kg per acre.",
                    micronutrients = "Boron 0.1% + Magnesium Sulphate 1% foliar spray to prevent leaf reddening & square drop.",
                    precaution = "Avoid excess nitrogen after Day 75, which attracts whiteflies and aphids."
                )
            ),
            stages = listOf(
                CropStageTask(
                    id = "cot_st_1",
                    dayStart = 0,
                    dayEnd = 20,
                    stageName = "Emergence & Seedling Care",
                    summary = "Stand establishment and early thrips protection",
                    dailyActions = listOf(
                        "Day 0–5: Verify germination and gap-fill missing hills by Day 8.",
                        "Day 12–18: Hoe between rows to break soil crust and aerate taproot.",
                        "Day 18–20: Inspect young terminal leaves for thrips curling."
                    ),
                    precautions = listOf(
                        "Thin extra seedlings leaving 1 healthy plant per hill by Day 15.",
                        "Keep field bunds weed-free to prevent mealybug build-up."
                    ),
                    irrigationTip = "Give light irrigation if dry spell > 10 days after germination."
                ),
                CropStageTask(
                    id = "cot_st_2",
                    dayStart = 21,
                    dayEnd = 55,
                    stageName = "Vegetative & Square Initiation",
                    summary = "Canopy building and sucking pest management",
                    dailyActions = listOf(
                        "Day 25–35: Place 12 yellow sticky traps/acre for whitefly and jassid tracking.",
                        "Day 35–45: Monitor Economic Threshold Level (ETL): 2 jassids/leaf or 6 whiteflies/leaf.",
                        "Day 45–55: Earthing up ridges to support growing plants against monsoon winds."
                    ),
                    precautions = listOf(
                        "Avoid tank-mixing 3+ chemicals; causes phytotoxicity and boll drop.",
                        "Check for wilt in patches after heavy rains."
                    ),
                    irrigationTip = "Critical moisture needed once squares appear around Day 40–45."
                ),
                CropStageTask(
                    id = "cot_st_3",
                    dayStart = 56,
                    dayEnd = 105,
                    stageName = "Flowering & Boll Development",
                    summary = "Rosette flower inspection & Pink Bollworm prevention",
                    dailyActions = listOf(
                        "Day 55–65: Install 4–5 pink bollworm pheromone traps/acre.",
                        "Day 70–85: Inspect 20 flowers/acre weekly for rosette blooms (pink bollworm).",
                        "Day 90–105: Apply potash/MgSO4 foliar nutrition to sustain heavy boll load."
                    ),
                    precautions = listOf(
                        "Destroy rosette flowers by plucking and crushing.",
                        "Never skip pheromone lure replacement every 30 days."
                    ),
                    irrigationTip = "Irrigate every 12–15 days during dry Oct weather for full boll size."
                ),
                CropStageTask(
                    id = "cot_st_4",
                    dayStart = 106,
                    dayEnd = 165,
                    stageName = "Boll Bursting & Clean Picking",
                    summary = "Dry boll opening, clean cotton storage & stalk termination",
                    dailyActions = listOf(
                        "Day 115–135: First picking of fully burst dry bolls after morning dew dries.",
                        "Day 140–155: Second clean picking; separate stained bolls from clean lint.",
                        "Day 160–165: Terminate crop timely—do not extend ratoon cotton past Jan."
                    ),
                    precautions = listOf(
                        "Store picked cotton in dry rooms away from plastic twine contamination.",
                        "Uproot stalks immediately after last picking to break pink bollworm lifecycle."
                    ),
                    irrigationTip = "Stop all irrigation once 30–40% bolls have burst."
                )
            ),
            spraySchedule = listOf(
                SprayScheduleItem(
                    id = "cot_sp_1",
                    dayOffset = 25,
                    dayRangeLabel = "Day 22–28",
                    stageLabel = "Early Vegetative",
                    targetPestOrDisease = "Thrips, Aphids & Jassids",
                    spraySolution = "Flonicamid 50% WG (60 g/acre) OR Imidacloprid 17.8% SL (60 ml/acre) in 200 L water.",
                    sprayType = "Insecticide",
                    precaution = "Rotate chemical groups; do not repeat the same neonicotinoid consecutively."
                ),
                SprayScheduleItem(
                    id = "cot_sp_2",
                    dayOffset = 48,
                    dayRangeLabel = "Day 45–52",
                    stageLabel = "Square Formation",
                    targetPestOrDisease = "Whitefly & Leaf Reddening",
                    spraySolution = "Pyriproxyfen 10% EC (400 ml/acre) + Magnesium Sulphate (10 g/L) + Neem Oil 1500 ppm.",
                    sprayType = "Insecticide + Nutrient",
                    precaution = "Avoid acephate/synthetic pyrethroids during early square stage to prevent whitefly flare-up."
                ),
                SprayScheduleItem(
                    id = "cot_sp_3",
                    dayOffset = 72,
                    dayRangeLabel = "Day 70–78",
                    stageLabel = "Peak Flowering",
                    targetPestOrDisease = "Pink Bollworm & Fungal Boll Rot",
                    spraySolution = "Profenofos 40% + Cypermethrin 4% EC (400 ml/acre) OR Emamectin Benzoate 5% SG (90 g/acre) + Copper Oxychloride (500 g/acre) if wet.",
                    sprayType = "Insecticide + Fungicide",
                    precaution = "Spray only when trap catch exceeds 8 moths/night for 3 consecutive days."
                ),
                SprayScheduleItem(
                    id = "cot_sp_4",
                    dayOffset = 98,
                    dayRangeLabel = "Day 95–105",
                    stageLabel = "Boll Development",
                    targetPestOrDisease = "Late Bollworm & Leaf Spot",
                    spraySolution = "Spinetoram 11.7% SC (170 ml/acre) + NPK 13:0:45 (1.5 kg/acre).",
                    sprayType = "Insecticide + Nutrient",
                    precaution = "Direct spray nozzle towards middle and lower canopy bolls."
                )
            )
        ),
        CropGuide(
            id = "turmeric",
            name = "Turmeric",
            localName = "Haldi / Halad",
            season = Season.KHARIF,
            durationDays = 255,
            logoResId = R.drawable.img_crop_turmeric,
            recommendedVarieties = "Salem, Rajapuri, Prathibha, Waigaon",
            sowingWindow = "15 May – 30 Jun 2027",
            defaultSowingYear = 2027,
            defaultSowingMonthZeroBased = Calendar.JUNE,
            defaultSowingDay = 5,
            seedRatePerAcre = "800 – 1,000 kg mother/finger rhizomes / acre",
            spacing = "45 cm × 20 cm on raised beds (120 cm wide)",
            sowingPrecautions = listOf(
                "Select disease-free, plump mother rhizomes (35–40 g) with 2–3 active buds.",
                "Always plant on raised beds with drip or furrow drainage; rhizome rot spreads fast in stagnant water.",
                "Apply 8–10 tonnes well-decomposed FYM + 2 kg Trichoderma viride per acre in beds before planting."
            ),
            seedTreatment = SeedTreatmentGuide(
                id = "turmeric_seed",
                chemicalTreatment = "Dip rhizomes for 30 mins in Carbendazim 50% WP (2 g/L) + Quinalphos 25% EC (2 ml/L) solution against rhizome rot & scale insects.",
                bioTreatment = "After drying, dip in Pseudomonas fluorescens (10 g/L) slurry before planting.",
                precautions = listOf(
                    "Dry dipped rhizomes in shade for 2–3 hours before planting.",
                    "Discard any soft, foul-smelling, or rotten rhizomes during sorting."
                )
            ),
            npkRatioPerAcre = "80 : 40 : 48 kg NPK + 15 kg ZnSO4 + 10 kg FeSO4 / acre",
            fertilizerSchedule = listOf(
                FertilizerStageDose(
                    id = "tur_fert_1",
                    timingLabel = "Basal Dose (At Bed Prep)",
                    dayOffset = 0,
                    nutrients = "SSP 150 kg + MOP 30 kg + Neem Cake 200 kg per acre.",
                    micronutrients = "Ferrous Sulphate 10 kg + Zinc Sulphate 15 kg / acre mixed with compost.",
                    precaution = "Never apply fresh un-rotted cow dung; it triggers rhizome fly and rot."
                ),
                FertilizerStageDose(
                    id = "tur_fert_2",
                    timingLabel = "First Earthing-Up (Day 45)",
                    dayOffset = 45,
                    nutrients = "Urea 45 kg + MOP 25 kg per acre.",
                    micronutrients = "Magnesium Sulphate 10 kg/acre.",
                    precaution = "Cover fertilizer immediately by earthing up soil onto beds."
                ),
                FertilizerStageDose(
                    id = "tur_fert_3",
                    timingLabel = "Rhizome Bulking (Day 90 & 120)",
                    dayOffset = 90,
                    nutrients = "Urea 45 kg + MOP 30 kg (split across Day 90 and Day 120).",
                    micronutrients = "Humic acid + Micronutrient grade foliar/drip application.",
                    precaution = "Stop nitrogen after Day 135 so rhizomes cure with high curcumin content."
                )
            ),
            stages = listOf(
                CropStageTask(
                    id = "tur_st_1",
                    dayStart = 0,
                    dayEnd = 35,
                    stageName = "Planting & Sprouting",
                    summary = "Mulching, moisture preservation & uniform shoot emergence",
                    dailyActions = listOf(
                        "Day 0–3: Plant rhizomes 5–7 cm deep; cover beds with dry leaf mulch or paddy straw.",
                        "Day 15–25: Monitor sprouting shoots; maintain light drip/sprinkler moisture.",
                        "Day 30–35: Hand-weed emerging grasses without disturbing shallow buds."
                    ),
                    precautions = listOf(
                        "Mulching lowers soil temperature by 4°C and boosts sprouting by 25%.",
                        "Never flood irrigate during sprouting."
                    ),
                    irrigationTip = "Light frequent irrigation every 4–5 days until monsoon stabilizes."
                ),
                CropStageTask(
                    id = "tur_st_2",
                    dayStart = 36,
                    dayEnd = 100,
                    stageName = "Tillering & Active Foliage",
                    summary = "Earthing up, leaf spot prevention & rhizome rot drenching",
                    dailyActions = listOf(
                        "Day 45–50: Apply 1st top dressing and perform 1st earthing up to cover emerging rhizomes.",
                        "Day 60–80: Inspect lower leaves for Colletotrichum leaf spot and Taphrina leaf blotch.",
                        "Day 90–100: Perform 2nd earthing up with 2nd fertilizer split."
                    ),
                    precautions = listOf(
                        "Exposed green rhizomes turn bitter and invite shoot borer.",
                        "If sudden yellowing/wilting appears, drench affected patch + surrounding beds immediately."
                    ),
                    irrigationTip = "Irrigate every 7–8 days during dry breaks; drain furrows promptly in heavy rain."
                ),
                CropStageTask(
                    id = "tur_st_3",
                    dayStart = 101,
                    dayEnd = 180,
                    stageName = "Rhizome Enlargement",
                    summary = "Shoot borer control & potassium-driven finger bulking",
                    dailyActions = listOf(
                        "Day 110–130: Watch central shoots for dead-heart / frass holes caused by Conogethes shoot borer.",
                        "Day 135–160: Apply potassium-rich fertigation/foliar spray for dense fingers.",
                        "Day 165–180: Remove severely diseased dry leaves to improve airflow."
                    ),
                    precautions = listOf(
                        "Avoid deep hoeing after Day 100 to prevent cutting lateral feeder roots.",
                        "Do not apply late urea."
                    ),
                    irrigationTip = "Steady moisture every 8–10 days during post-monsoon winter transition."
                ),
                CropStageTask(
                    id = "tur_st_4",
                    dayStart = 181,
                    dayEnd = 255,
                    stageName = "Curcumin Maturity & Harvesting",
                    summary = "Foliage drying, irrigation cutoff & clean rhizome digging",
                    dailyActions = listOf(
                        "Day 210–230: Leaves naturally turn yellow and dry down; withhold irrigation completely.",
                        "Day 240–255: Cut dried tops 5 cm above ground, wait 7 days, then dig rhizomes carefully.",
                        "Post-harvest: Clean soil, separate mother & finger rhizomes for curing/boiling."
                    ),
                    precautions = listOf(
                        "Stopping water 20–25 days before harvest increases dry recovery & curcumin %.",
                        "Keep best mother rhizomes in cool dry sand pit for 2027 seed."
                    ),
                    irrigationTip = "Stop all irrigation 20–25 days prior to harvesting."
                )
            ),
            spraySchedule = listOf(
                SprayScheduleItem(
                    id = "tur_sp_1",
                    dayOffset = 45,
                    dayRangeLabel = "Day 40–50",
                    stageLabel = "Active Tillering",
                    targetPestOrDisease = "Rhizome Rot (Pythium) Soil Drench",
                    spraySolution = "Metalaxyl-M 4% + Mancozeb 64% WP (2.5 g/L water) soil drench around plant base OR Trichoderma viride 5 g/L.",
                    sprayType = "Fungicide Drench",
                    precaution = "Drench early morning around root zone when soil is slightly moist."
                ),
                SprayScheduleItem(
                    id = "tur_sp_2",
                    dayOffset = 70,
                    dayRangeLabel = "Day 65–75",
                    stageLabel = "Foliage Expansion",
                    targetPestOrDisease = "Leaf Blotch (Taphrina) & Leaf Spot",
                    spraySolution = "Azoxystrobin 23% SC (1 ml/L) OR Mancozeb 75% WP (2.5 g/L) + Sticker.",
                    sprayType = "Fungicide",
                    precaution = "Use non-ionic spreader/sticker because turmeric leaves are waxy."
                ),
                SprayScheduleItem(
                    id = "tur_sp_3",
                    dayOffset = 105,
                    dayRangeLabel = "Day 100–115",
                    stageLabel = "Shoot Borer Window",
                    targetPestOrDisease = "Conogethes Shoot Borer & Scale",
                    spraySolution = "Lamda-Cyhalothrin 5% EC (1 ml/L) OR Chlorantraniliprole 18.5% SC (0.4 ml/L) + Chelated Micronutrient.",
                    sprayType = "Insecticide",
                    precaution = "Direct spray into central leaf whorls where borer larvae enter."
                ),
                SprayScheduleItem(
                    id = "tur_sp_4",
                    dayOffset = 140,
                    dayRangeLabel = "Day 135–145",
                    stageLabel = "Rhizome Bulking",
                    targetPestOrDisease = "Late Leaf Spot & Curcumin Fill",
                    spraySolution = "Propiconazole 25% EC (1 ml/L) + NPK 0:0:50 (5 g/L) foliar spray.",
                    sprayType = "Foliar Nutrient + Fungicide",
                    precaution = "Ensure 30-day gap before any early harvest."
                )
            )
        )
    )
}
