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

object RabiCropData {
    val crops: List<CropGuide> = listOf(
        CropGuide(
            id = "gram",
            name = "Gram (Chickpea)",
            localName = "Chana / Harbhara",
            season = Season.RABI,
            durationDays = 108,
            logoResId = R.drawable.img_crop_gram,
            recommendedVarieties = "JG-11, Vijay, Digvijay, Phule Vikram",
            sowingWindow = "15 Oct – 20 Nov 2027",
            defaultSowingYear = 2027,
            defaultSowingMonthZeroBased = Calendar.OCTOBER,
            defaultSowingDay = 28,
            seedRatePerAcre = "28 – 32 kg / acre (Desi) · 36–40 kg (Kabuli)",
            spacing = "30 cm × 10 cm (5–7 cm depth)",
            sowingPrecautions = listOf(
                "Sow in conserved post-monsoon soil moisture when day temperatures drop below 30°C to avoid collar rot.",
                "Place seed slightly deeper (5–7 cm) in rainfed black soil so roots tap residual moisture.",
                "Avoid sowing in wilt-sick plots where gram was grown consecutively for 2 years."
            ),
            seedTreatment = SeedTreatmentGuide(
                id = "gram_seed",
                chemicalTreatment = "Carboxin + Thiram (3 g/kg seed) OR Carbendazim 50% WP (2 g/kg) against Fusarium wilt & dry root rot.",
                bioTreatment = "Trichoderma viride (5 g/kg) + Rhizobium ciceri (200 g) + PSB (200 g) per 10 kg seed.",
                precautions = listOf(
                    "Do chemical treatment 24 hours before or at least 2 hours before Rhizobium coating.",
                    "Dry inoculated seed under shade only; direct sun kills Rhizobium."
                )
            ),
            npkRatioPerAcre = "10 : 24 : 12 kg NPK + 8 kg Sulphur / acre",
            fertilizerSchedule = listOf(
                FertilizerStageDose(
                    id = "gram_fert_1",
                    timingLabel = "Basal Dose (At Sowing)",
                    dayOffset = 0,
                    nutrients = "DAP 50 kg + MOP 15 kg per acre drilled below seed.",
                    micronutrients = "Bentonite Sulphur 8 kg + Zinc Sulphate 5 kg/acre.",
                    precaution = "Avoid top-dressing granular Urea on rainfed gram; causes excess foliage & wilt."
                ),
                FertilizerStageDose(
                    id = "gram_fert_2",
                    timingLabel = "Pre-Flowering Foliar Feed",
                    dayOffset = 38,
                    nutrients = "2% Urea (20 g/L) OR NPK 19:19:19 (5 g/L) foliar spray.",
                    micronutrients = "Boron 0.1% + Ferrous Sulphate 0.5% if foliage looks pale.",
                    precaution = "Spray in late afternoon; avoid spraying if frost is forecast."
                ),
                FertilizerStageDose(
                    id = "gram_fert_3",
                    timingLabel = "Pod Filling Booster",
                    dayOffset = 65,
                    nutrients = "NPK 0:52:34 (Mono Potassium Phosphate) @ 5 g/L foliar spray.",
                    micronutrients = "Pulse Magic / Boron 1 g/L for higher pod retention.",
                    precaution = "Do not apply irrigation during peak flowering; irrigate only pre-flowering or early pod stage."
                )
            ),
            stages = listOf(
                CropStageTask(
                    id = "gram_st_1",
                    dayStart = 0,
                    dayEnd = 15,
                    stageName = "Sowing & Germination",
                    summary = "Deep-moisture germination & collar rot watch",
                    dailyActions = listOf(
                        "Day 0–2: Sow treated seed at 5–7 cm depth; apply Pendimethalin 30% EC @ 1 L/acre if irrigated.",
                        "Day 7–10: Check uniform emergence and monitor for cutworm nibbling near ground level.",
                        "Day 12–15: Pull out any sudden-wilting seedlings showing white fungal web at collar."
                    ),
                    precautions = listOf(
                        "Never give heavy flood irrigation right after sowing on heavy clay; it suffocates seedlings.",
                        "Keep bird perches ready if field borders have trees."
                    ),
                    irrigationTip = "Usually sown on pre-sowing conserved moisture; light sprinkler only if topsoil is dry."
                ),
                CropStageTask(
                    id = "gram_st_2",
                    dayStart = 16,
                    dayEnd = 42,
                    stageName = "Branching & Nipping",
                    summary = "Weed control, pinching (nipping) for more branches",
                    dailyActions = listOf(
                        "Day 20–25: Complete first hand-weeding / hoeing.",
                        "Day 30–35: Perform light nipping (pinching terminal bud tips) on tall irrigated plants to boost lateral branching.",
                        "Day 38–42: Install 10–12 T-shaped bird perches & 4 Helicoverpa pheromone traps per acre."
                    ),
                    precautions = listOf(
                        "Do not nip rainfed stunted plants; nip only vigorous vegetative tops before flowering.",
                        "Watch closely for early Helicoverpa eggs on tender leaflets."
                    ),
                    irrigationTip = "First critical irrigation at Day 35–40 (pre-flowering) if soil shows cracking."
                ),
                CropStageTask(
                    id = "gram_st_3",
                    dayStart = 43,
                    dayEnd = 78,
                    stageName = "Flowering & Pod Setting",
                    summary = "Pod borer (Ghate Ali) control & moisture balance",
                    dailyActions = listOf(
                        "Day 45–55: Inspect 20 plants weekly; spray immediately if 1 larva/meter row is spotted.",
                        "Day 60–70: Give light protective irrigation during early pod formation.",
                        "Day 72–78: Check lower stems for Ascochyta blight or dry root rot."
                    ),
                    precautions = listOf(
                        "Never flood-irrigate during full bloom; excess water causes flower drop & wilt.",
                        "Evening spraying maximizes contact with nocturnal pod borer larvae."
                    ),
                    irrigationTip = "Second critical light irrigation at Day 60–65 (pod development)."
                ),
                CropStageTask(
                    id = "gram_st_4",
                    dayStart = 79,
                    dayEnd = 108,
                    stageName = "Pod Maturation & Harvest",
                    summary = "Golden pod drying & clean threshing",
                    dailyActions = listOf(
                        "Day 85–95: Withhold all water as pods turn straw-yellow.",
                        "Day 100–108: Harvest when 85–90% pods dry and turn reddish-brown.",
                        "Post-harvest: Sun-dry for 3 days to < 9% moisture; store with dried neem leaves."
                    ),
                    precautions = listOf(
                        "Harvest in early morning to reduce pod dropping.",
                        "Store in airtight bins to prevent pulse beetle (bruchids)."
                    ),
                    irrigationTip = "No irrigation needed after Day 75."
                )
            ),
            spraySchedule = listOf(
                SprayScheduleItem(
                    id = "gram_sp_1",
                    dayOffset = 32,
                    dayRangeLabel = "Day 30–35",
                    stageLabel = "Pre-Flowering",
                    targetPestOrDisease = "Early Pod Borer (Helicoverpa) Preventive",
                    spraySolution = "Neem Seed Kernel Extract (NSKE 5%) OR Azadirachtin 1500 ppm (3 ml/L) + HaNPV 250 LE/acre.",
                    sprayType = "Bio-Insecticide",
                    precaution = "Spray HaNPV in the evening because UV sunlight degrades viral biopesticides."
                ),
                SprayScheduleItem(
                    id = "gram_sp_2",
                    dayOffset = 52,
                    dayRangeLabel = "Day 48–56",
                    stageLabel = "50% Flowering / Early Pod",
                    targetPestOrDisease = "Gram Pod Borer (Ghate Ali) & Flower Retention",
                    spraySolution = "Emamectin Benzoate 5% SG (80 g/acre) OR Chlorantraniliprole 18.5% SC (60 ml/acre) in 200 L water.",
                    sprayType = "Insecticide",
                    precaution = "Use 200 L water/acre for full coverage; avoid spraying mid-morning when bees forage."
                ),
                SprayScheduleItem(
                    id = "gram_sp_3",
                    dayOffset = 68,
                    dayRangeLabel = "Day 65–72",
                    stageLabel = "Pod Filling",
                    targetPestOrDisease = "Late Pod Borer & Grain Weight",
                    spraySolution = "Flubendiamide 39.35% SC (40 ml/acre) + NPK 0:52:34 (1 kg/acre).",
                    sprayType = "Insecticide + Nutrient",
                    precaution = "Rotate active ingredients; observe 14-day pre-harvest interval."
                )
            )
        ),
        CropGuide(
            id = "wheat",
            name = "Wheat",
            localName = "Gehu / Gahu",
            season = Season.RABI,
            durationDays = 120,
            logoResId = R.drawable.img_crop_wheat,
            recommendedVarieties = "HD-2189, Lokwan, GW-496, MACS-6222, DBW-187",
            sowingWindow = "01 Nov – 30 Nov 2027",
            defaultSowingYear = 2027,
            defaultSowingMonthZeroBased = Calendar.NOVEMBER,
            defaultSowingDay = 12,
            seedRatePerAcre = "40 – 45 kg / acre (Timely) · 50 kg (Late)",
            spacing = "20 – 22.5 cm row spacing (4–5 cm depth)",
            sowingPrecautions = listOf(
                "Target average daily temperature of 20–22°C at sowing; heat > 25°C reduces tillering.",
                "Never sow deeper than 5 cm; deep placement weakens Crown Root Initiation (CRI).",
                "Cross-check drill calibration for even 20 cm rows so Phalaris minor weeds are shaded out."
            ),
            seedTreatment = SeedTreatmentGuide(
                id = "wheat_seed",
                chemicalTreatment = "Carboxin 75% WP (2.5 g/kg seed) OR Tebuconazole 2% DS (1.25 g/kg) against loose smut & Karnal bunt.",
                bioTreatment = "Azotobacter (250 g) + PSB (250 g) per 10 kg seed (plus Chlorpyrifos 20 EC @ 4 ml/kg if termite-prone).",
                precautions = listOf(
                    "If termites are common in sandy soil, treat with Chlorpyrifos first and shade-dry overnight before sowing.",
                    "Do not store chemically treated leftover wheat for food/feed."
                )
            ),
            npkRatioPerAcre = "48 : 24 : 16 kg NPK + 10 kg Zinc Sulphate / acre",
            fertilizerSchedule = listOf(
                FertilizerStageDose(
                    id = "wheat_fert_1",
                    timingLabel = "Basal Dose (At Sowing)",
                    dayOffset = 0,
                    nutrients = "DAP 52 kg + MOP 26 kg + Urea 25 kg per acre.",
                    micronutrients = "Zinc Sulphate (21%) 10 kg/acre in zinc-deficient soils.",
                    precaution = "Drill fertilizer 2–3 cm below seed bed before sowing."
                ),
                FertilizerStageDose(
                    id = "wheat_fert_2",
                    timingLabel = "CRI Stage Top Dressing (Day 21)",
                    dayOffset = 21,
                    nutrients = "Urea 35 kg per acre immediately after 1st CRI irrigation.",
                    micronutrients = "Ferrous Sulphate 0.5% foliar spray if pale yellow stripes appear.",
                    precaution = "Broadcast urea only after irrigation water soaks in—never before flooding."
                ),
                FertilizerStageDose(
                    id = "wheat_fert_3",
                    timingLabel = "Tillering / Jointing (Day 42)",
                    dayOffset = 42,
                    nutrients = "Urea 30 kg per acre at second irrigation.",
                    micronutrients = "NPK 19:19:19 foliar spray @ 1 kg/acre if crop shows cold stress.",
                    precaution = "Do not apply nitrogen after ear emergence (Day 65+) as it causes lodging."
                )
            ),
            stages = listOf(
                CropStageTask(
                    id = "wheat_st_1",
                    dayStart = 0,
                    dayEnd = 25,
                    stageName = "Germination & Crown Root (CRI)",
                    summary = "Most critical irrigation window at Day 21 for tillers",
                    dailyActions = listOf(
                        "Day 0–7: Check row emergence; maintain border bunds for uniform check-basin irrigation.",
                        "Day 20–22: Give 1st critical CRI irrigation (never delay past Day 23!).",
                        "Day 22–25: Top-dress 1st Urea split once field is walkable."
                    ),
                    precautions = listOf(
                        "Missing the Day 21 CRI irrigation permanently reduces productive tillers by 25–30%.",
                        "Avoid standing water > 12 hours in heavy black soils."
                    ),
                    irrigationTip = "Mandatory 1st Irrigation at Day 21 (Crown Root Initiation)."
                ),
                CropStageTask(
                    id = "wheat_st_2",
                    dayStart = 26,
                    dayEnd = 55,
                    stageName = "Tillering & Weed Control",
                    summary = "Phalaris minor / broadleaf weed control & active tillers",
                    dailyActions = listOf(
                        "Day 30–35: Apply selective post-emergence weedicide if grassy/broadleaf weeds exceed threshold.",
                        "Day 40–45: Give 2nd irrigation (late tillering) + final Urea top-dressing.",
                        "Day 50–55: Inspect leaf undersides for aphid colonies & yellow/brown rust pustules."
                    ),
                    precautions = listOf(
                        "Use flat-fan nozzle for weedicide spray with clean water; never overlap spray swaths.",
                        "Check soil for zinc deficiency (bronzing/rusty spots on middle leaves)."
                    ),
                    irrigationTip = "2nd Irrigation at Day 40–45 (Active Tillering)."
                ),
                CropStageTask(
                    id = "wheat_st_3",
                    dayStart = 56,
                    dayEnd = 92,
                    stageName = "Booting, Flowering & Milk Stage",
                    summary = "Ear emergence, rust shield & aphid management",
                    dailyActions = listOf(
                        "Day 60–65: 3rd irrigation at late jointing / booting stage.",
                        "Day 75–82: 4th irrigation at flowering / early milk stage (calm wind days only!).",
                        "Day 83–92: Watch earheads for aphids and black/brown rust."
                    ),
                    precautions = listOf(
                        "NEVER irrigate during strong winds once ears emerge—tall wheat lodges flat!",
                        "Inspect neighboring fields for rust spores."
                    ),
                    irrigationTip = "3rd Irrigation at Day 60–65; 4th Irrigation at Day 80–85."
                ),
                CropStageTask(
                    id = "wheat_st_4",
                    dayStart = 93,
                    dayEnd = 120,
                    stageName = "Dough Stage & Harvesting",
                    summary = "Grain hardening, final dough irrigation & combine harvest",
                    dailyActions = listOf(
                        "Day 95–100: Final light 5th irrigation at soft dough stage if weather turns hot.",
                        "Day 105–112: Stop water; golden straw indicates physiological maturity.",
                        "Day 115–120: Harvest when grain snaps cleanly under teeth (< 14% moisture)."
                    ),
                    precautions = listOf(
                        "Keep fire-safety water drum ready near combine harvesting.",
                        "Dry grain to < 12% moisture before bagging."
                    ),
                    irrigationTip = "Final light 5th irrigation at Day 95–100; stop by Day 105."
                )
            ),
            spraySchedule = listOf(
                SprayScheduleItem(
                    id = "wheat_sp_1",
                    dayOffset = 32,
                    dayRangeLabel = "Day 30–35",
                    stageLabel = "Active Tillering",
                    targetPestOrDisease = "Phalaris minor & Broadleaf Weeds",
                    spraySolution = "Sulfosulfuron 75% + Metsulfuron 5% WG (16 g/acre) OR Clodinafop + Metsulfuron in 150 L water.",
                    sprayType = "Herbicide",
                    precaution = "Spray on moist soil 4–5 days after CRI irrigation using flat-fan nozzle."
                ),
                SprayScheduleItem(
                    id = "wheat_sp_2",
                    dayOffset = 58,
                    dayRangeLabel = "Day 55–62",
                    stageLabel = "Booting Stage",
                    targetPestOrDisease = "Yellow / Brown Rust & Zinc-Iron Support",
                    spraySolution = "Propiconazole 25% EC (200 ml/acre) + Zinc EDTA (150 g/acre) if rust pustules appear.",
                    sprayType = "Fungicide + Nutrient",
                    precaution = "Spray immediately upon spotting first orange/yellow stripe pustules."
                ),
                SprayScheduleItem(
                    id = "wheat_sp_3",
                    dayOffset = 80,
                    dayRangeLabel = "Day 76–84",
                    stageLabel = "Earhead / Milk Stage",
                    targetPestOrDisease = "Earhead Aphid & Grain Filling",
                    spraySolution = "Thiamethoxam 25% WG (40 g/acre) + NPK 0:0:50 (1 kg/acre) in 200 L water.",
                    sprayType = "Insecticide + Nutrient",
                    precaution = "Spray only if > 10 aphids/earhead are counted on 10 random ears."
                )
            )
        ),
        CropGuide(
            id = "jowar",
            name = "Jowar (Rabi Sorghum)",
            localName = "Shalu / Jwari",
            season = Season.RABI,
            durationDays = 118,
            logoResId = R.drawable.img_crop_jowar,
            recommendedVarieties = "Maldandi M-35-1, Phule Vasudha, Phule Revati, CSV-29R",
            sowingWindow = "20 Sep – 25 Oct 2027",
            defaultSowingYear = 2027,
            defaultSowingMonthZeroBased = Calendar.OCTOBER,
            defaultSowingDay = 5,
            seedRatePerAcre = "4 – 5 kg / acre",
            spacing = "45 cm × 15 cm (4–5 cm depth)",
            sowingPrecautions = listOf(
                "Sow timely between late Sep and mid-Oct to escape severe shoot fly attack.",
                "Maintain compartmental bunding before sowing to harvest every drop of late September rain.",
                "Never sow in waterlogged depressions; sorghum seedlings yellow rapidly in wet feet."
            ),
            seedTreatment = SeedTreatmentGuide(
                id = "jowar_seed",
                chemicalTreatment = "Imidacloprid 48% FS (12 ml/kg seed) OR Thiamethoxam 30% FS (10 ml/kg) for shoot fly + Thiram (3 g/kg) against smut.",
                bioTreatment = "Azospirillum (250 g) + PSB (250 g) per 10 kg seed.",
                precautions = listOf(
                    "Shoot fly seed treatment is essential if sowing gets delayed past Oct 10.",
                    "Dry in shade before mixing Azospirillum."
                )
            ),
            npkRatioPerAcre = "32 : 16 : 16 kg NPK (Irrigated) · 20 : 10 : 0 (Rainfed) / acre",
            fertilizerSchedule = listOf(
                FertilizerStageDose(
                    id = "jowar_fert_1",
                    timingLabel = "Basal Dose (At Sowing)",
                    dayOffset = 0,
                    nutrients = "DAP 35 kg + Urea 20 kg + MOP 25 kg per acre drilled deep at sowing.",
                    micronutrients = "Zinc Sulphate 8 kg/acre once every 2 years.",
                    precaution = "In rainfed Rabi jowar, apply 100% fertilizer as basal deep-placed into moist soil."
                ),
                FertilizerStageDose(
                    id = "jowar_fert_2",
                    timingLabel = "Knee-High Top Dressing (Irrigated Only)",
                    dayOffset = 32,
                    nutrients = "Urea 25 kg per acre (only for irrigated plots; skip in dryland).",
                    micronutrients = "Ferrous Sulphate 0.5% foliar spray if interveinal chlorosis appears.",
                    precaution = "Never top-dress dry urea on unirrigated rainfed jowar."
                )
            ),
            stages = listOf(
                CropStageTask(
                    id = "jowar_st_1",
                    dayStart = 0,
                    dayEnd = 21,
                    stageName = "Sowing, Thinning & Shoot Fly Window",
                    summary = "Plant spacing & protecting central shoot from dead-heart",
                    dailyActions = listOf(
                        "Day 0–3: Sow at 45 × 15 cm into conserved moisture.",
                        "Day 10–15: Thin weak plants keeping 1 healthy plant every 15 cm; pull out shoot-fly dead-hearts.",
                        "Day 18–21: First hoeing to create dust mulch that locks soil moisture."
                    ),
                    precautions = listOf(
                        "Dust-mulching by shallow hoeing saves 25% soil moisture in rainfed black soil.",
                        "Destroy dead-heart seedlings immediately to prevent fly multiplication."
                    ),
                    irrigationTip = "Dryland Maldandi grows on conserved moisture; give 1 light irrigation at Day 25 if irrigated."
                ),
                CropStageTask(
                    id = "jowar_st_2",
                    dayStart = 22,
                    dayEnd = 55,
                    stageName = "Knee-High & Stem Elongation",
                    summary = "Stem borer & aphid (Chikta) surveillance",
                    dailyActions = listOf(
                        "Day 28–35: Second inter-row hoeing before canopy closes.",
                        "Day 38–48: Check leaf whorls for Fall Armyworm / stem borer pinholes.",
                        "Day 50–55: Watch leaf undersides for sugarcane aphid (honeydew shine)."
                    ),
                    precautions = listOf(
                        "Check central whorl early morning for larvae frass.",
                        "Avoid moisture stress during boot-leaf swelling."
                    ),
                    irrigationTip = "Critical irrigation at Day 45–50 (Boot-leaf stage) if irrigation is available."
                ),
                CropStageTask(
                    id = "jowar_st_3",
                    dayStart = 56,
                    dayEnd = 90,
                    stageName = "Panicle Emergence & Grain Filling",
                    summary = "Earhead midge, aphid control & bird scaring",
                    dailyActions = listOf(
                        "Day 60–70: Inspect emerging earheads for sorghum midge & head bug.",
                        "Day 72–85: Monitor aphid honeydew (Chikta) which ruins fodder quality too.",
                        "Day 80–90: Start morning/evening bird scaring during milky grain stage."
                    ),
                    precautions = listOf(
                        "Never spray harsh insecticides during active morning anther shedding (pollination).",
                        "Aphid honeydew drops fodder value; treat early."
                    ),
                    irrigationTip = "Critical irrigation at Day 70–75 (Flowering / Milk stage)."
                ),
                CropStageTask(
                    id = "jowar_st_4",
                    dayStart = 91,
                    dayEnd = 118,
                    stageName = "Physiological Maturity & Harvest",
                    summary = "Black-layer grain check & clean Kadbi fodder harvest",
                    dailyActions = listOf(
                        "Day 100–108: Check black spot at grain base (physiological maturity).",
                        "Day 112–118: Cut stalks near ground, dry panicles 4–5 days, and thresh clean.",
                        "Post-harvest: Stack dry Kadbi fodder safely off wet ground."
                    ),
                    precautions = listOf(
                        "Do not harvest too late or grains shatter and birds cause heavy loss.",
                        "Dry grain below 11% moisture before storage."
                    ),
                    irrigationTip = "Withhold irrigation completely after Day 85."
                )
            ),
            spraySchedule = listOf(
                SprayScheduleItem(
                    id = "jowar_sp_1",
                    dayOffset = 14,
                    dayRangeLabel = "Day 12–18",
                    stageLabel = "Seedling Stage",
                    targetPestOrDisease = "Sorghum Shoot Fly (if seed untreated)",
                    spraySolution = "Cypermethrin 10% EC (1.5 ml/L) OR Neem Oil 1500 ppm (3 ml/L) if dead-hearts > 5%.",
                    sprayType = "Insecticide",
                    precaution = "Skip this spray if seeds were already treated with Imidacloprid/Thiamethoxam."
                ),
                SprayScheduleItem(
                    id = "jowar_sp_2",
                    dayOffset = 38,
                    dayRangeLabel = "Day 35–42",
                    stageLabel = "Whorl Stage",
                    targetPestOrDisease = "Stem Borer & Fall Armyworm",
                    spraySolution = "Emamectin Benzoate 5% SG (0.4 g/L) OR Spinetoram 11.7% SC (0.5 ml/L) directed into whorl.",
                    sprayType = "Insecticide",
                    precaution = "Use higher water volume with nozzle aimed directly inside plant whorl."
                ),
                SprayScheduleItem(
                    id = "jowar_sp_3",
                    dayOffset = 68,
                    dayRangeLabel = "Day 65–74",
                    stageLabel = "Panicle / Milk Stage",
                    targetPestOrDisease = "Aphids (Chikta) & Earhead Bug",
                    spraySolution = "Flonicamid 50% WG (60 g/acre) OR Thiamethoxam 25% WG (40 g/acre) in 200 L water.",
                    sprayType = "Insecticide",
                    precaution = "Maintain 21-day gap before harvesting stalks for green fodder."
                )
            )
        )
    )
}

object CropCatalog {
    val allCrops: List<CropGuide> = KharifCropData.crops + RabiCropData.crops

    val presetLogoOptions: List<Pair<String, Int>> = listOf(
        "preset:soybean" to R.drawable.img_crop_soybean,
        "preset:cotton" to R.drawable.img_crop_cotton,
        "preset:turmeric" to R.drawable.img_crop_turmeric,
        "preset:gram" to R.drawable.img_crop_gram,
        "preset:wheat" to R.drawable.img_crop_wheat,
        "preset:jowar" to R.drawable.img_crop_jowar
    )

    fun resolvePresetLogoRes(logoPath: String?): Int? {
        return when (logoPath) {
            "preset:soybean" -> R.drawable.img_crop_soybean
            "preset:cotton" -> R.drawable.img_crop_cotton
            "preset:turmeric" -> R.drawable.img_crop_turmeric
            "preset:gram" -> R.drawable.img_crop_gram
            "preset:wheat" -> R.drawable.img_crop_wheat
            "preset:jowar" -> R.drawable.img_crop_jowar
            else -> null
        }
    }

    fun bySeason(season: Season): List<CropGuide> = allCrops.filter { it.season == season }

    fun byId(cropId: String, crops: List<CropGuide> = allCrops): CropGuide =
        crops.firstOrNull { it.id == cropId }
            ?: allCrops.firstOrNull { it.id == cropId }
            ?: allCrops.first()

    fun buildCustomCropGuide(
        cropId: String,
        name: String,
        localName: String,
        season: Season,
        durationDays: Int,
        sowingWindow: String,
        recommendedVarieties: String,
        seedRatePerAcre: String,
        spacing: String,
        npkRatioPerAcre: String,
        logoPath: String,
        notes: String
    ): CropGuide {
        val isKharif = season == Season.KHARIF
        val cleanName = name.trim()
        val cleanLocal = localName.trim().ifBlank { "Custom Crop" }
        val cleanWindow = sowingWindow.trim().ifBlank {
            if (isKharif) "15 Jun – 15 Jul 2027" else "15 Oct – 25 Nov 2027"
        }
        val cleanDuration = durationDays.coerceIn(45, 365)
        val cleanVarieties = recommendedVarieties.trim().ifBlank { "Regional Improved / Certified Hybrid" }
        val cleanSeedRate = seedRatePerAcre.trim().ifBlank { "As per local Krishi Kendra pack label" }
        val cleanSpacing = spacing.trim().ifBlank { "45 cm × 15 cm" }
        val cleanNpk = npkRatioPerAcre.trim().ifBlank { "40 : 20 : 20 kg NPK / acre (adjust by soil test)" }
        val presetRes = resolvePresetLogoRes(logoPath)
        val fileLogoPath = if (presetRes == null && logoPath.isNotBlank()) logoPath else null

        val stage1End = (cleanDuration * 0.15).toInt().coerceAtLeast(10)
        val stage2End = (cleanDuration * 0.45).toInt().coerceAtLeast(stage1End + 10)
        val stage3End = (cleanDuration * 0.78).toInt().coerceAtLeast(stage2End + 15)

        return CropGuide(
            id = cropId,
            name = cleanName,
            localName = cleanLocal,
            season = season,
            durationDays = cleanDuration,
            recommendedVarieties = cleanVarieties,
            sowingWindow = cleanWindow,
            defaultSowingYear = 2027,
            defaultSowingMonthZeroBased = if (isKharif) Calendar.JUNE else Calendar.OCTOBER,
            defaultSowingDay = if (isKharif) 20 else 25,
            seedRatePerAcre = cleanSeedRate,
            spacing = cleanSpacing,
            sowingPrecautions = listOfNotNull(
                "Prepare a well-drained, weed-free seedbed before sowing $cleanName.",
                "Maintain uniform sowing depth and check germination 7 days after sowing.",
                notes.trim().takeIf { it.isNotBlank() }?.let { "Farmer Note: $it" }
            ),
            seedTreatment = SeedTreatmentGuide(
                id = "${cropId}_seed",
                chemicalTreatment = "Treat seed/planting material with recommended fungicide (e.g., Thiram/Carboxin @ 2–3 g/kg) against damping-off.",
                bioTreatment = "Coat in shade with Trichoderma + PSB / crop-specific bio-culture before sowing.",
                precautions = listOf(
                    "Dry bio-coated seed strictly in shade before sowing.",
                    "Use gloves while handling chemically treated seed."
                )
            ),
            npkRatioPerAcre = cleanNpk,
            fertilizerSchedule = listOf(
                FertilizerStageDose(
                    id = "${cropId}_fert_1",
                    timingLabel = "Basal Dose (At Sowing)",
                    dayOffset = 0,
                    nutrients = "Apply full Phosphorus, Potash, and 50% Nitrogen at sowing ($cleanNpk).",
                    micronutrients = "Zinc + Sulphur basal if soil test shows deficiency.",
                    precaution = "Keep fertilizer 5 cm away from seed to avoid germination burn."
                ),
                FertilizerStageDose(
                    id = "${cropId}_fert_2",
                    timingLabel = "Vegetative Top Dressing",
                    dayOffset = (cleanDuration * 0.28).toInt().coerceAtLeast(20),
                    nutrients = "Remaining Nitrogen split when soil moisture is adequate.",
                    micronutrients = "Foliar NPK 19:19:19 (5 g/L) if early vigor is slow.",
                    precaution = "Never apply urea on dry soil without moisture or light irrigation."
                )
            ),
            stages = listOf(
                CropStageTask(
                    id = "${cropId}_st_1",
                    dayStart = 0,
                    dayEnd = stage1End,
                    stageName = "Sowing & Establishment",
                    summary = "Uniform germination and seedling protection",
                    dailyActions = listOf(
                        "Day 0–3: Complete sowing with proper drainage furrows.",
                        "Day 7–$stage1End: Verify plant stand and fill any large gaps."
                    ),
                    precautions = listOf("Avoid waterlogging around emerging seedlings."),
                    irrigationTip = "Keep top 10 cm moist without stagnation."
                ),
                CropStageTask(
                    id = "${cropId}_st_2",
                    dayStart = stage1End + 1,
                    dayEnd = stage2End,
                    stageName = "Vegetative Growth & Weeding",
                    summary = "Canopy building, hoeing, and nutrition",
                    dailyActions = listOf(
                        "Keep plot weed-free through hoeing/inter-cultivation.",
                        "Monitor undersides of young leaves for sucking pests."
                    ),
                    precautions = listOf("Remove diseased plants early to protect neighbors."),
                    irrigationTip = "Irrigate at critical dry intervals exceeding 10–12 days."
                ),
                CropStageTask(
                    id = "${cropId}_st_3",
                    dayStart = stage2End + 1,
                    dayEnd = stage3End,
                    stageName = "Flowering & Yield Formation",
                    summary = "Pollination, grain/fruit fill & pest protection",
                    dailyActions = listOf(
                        "Maintain steady moisture during flowering and fruit/grain fill.",
                        "Monitor traps and foliage weekly; use Farmer's Mind plan for timely steps."
                    ),
                    precautions = listOf("Avoid harsh midday sprays when pollinators are active."),
                    irrigationTip = "Critical moisture window—avoid stress."
                ),
                CropStageTask(
                    id = "${cropId}_st_4",
                    dayStart = stage3End + 1,
                    dayEnd = cleanDuration,
                    stageName = "Maturity & Harvesting",
                    summary = "Irrigation cutoff, clean harvest & safe storage",
                    dailyActions = listOf(
                        "Stop irrigation 10–15 days prior to maturity.",
                        "Harvest cleanly in dry weather and dry produce before storage."
                    ),
                    precautions = listOf("Store in clean, dry, pest-proof bags/bins."),
                    irrigationTip = "Withhold irrigation before harvest."
                )
            ),
            spraySchedule = listOf(
                SprayScheduleItem(
                    id = "${cropId}_sp_1",
                    dayOffset = (cleanDuration * 0.25).toInt().coerceAtLeast(18),
                    dayRangeLabel = "Vegetative Check",
                    stageLabel = "Early Growth",
                    targetPestOrDisease = "Sucking Pests & Preventive Foliage Care",
                    spraySolution = "Neem Oil 1500 ppm (3 ml/L) OR targeted pest control based on scouting.",
                    sprayType = "Preventive / IPM",
                    precaution = "Spray in calm morning or evening hours; verify ETL before chemical sprays."
                ),
                SprayScheduleItem(
                    id = "${cropId}_sp_2",
                    dayOffset = (cleanDuration * 0.55).toInt().coerceAtLeast(45),
                    dayRangeLabel = "Flowering / Fill Check",
                    stageLabel = "Reproductive Stage",
                    targetPestOrDisease = "Borer / Fungal Spot & Micronutrient Boost",
                    spraySolution = "Targeted crop-safe fungicide/bio-control + Potash foliar feed if needed.",
                    sprayType = "Protective",
                    precaution = "Observe label pre-harvest waiting period."
                )
            ),
            logoResId = presetRes ?: R.drawable.img_crop_soybean,
            customLogoPath = fileLogoPath,
            isCustom = true
        )
    }

    fun defaultSowingMillis(crop: CropGuide): Long {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, crop.defaultSowingYear)
            set(Calendar.MONTH, crop.defaultSowingMonthZeroBased)
            set(Calendar.DAY_OF_MONTH, crop.defaultSowingDay)
            set(Calendar.HOUR_OF_DAY, 8)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun formatDate(millis: Long): String {
        val sdf = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
        return sdf.format(Date(millis))
    }

    fun formatDateTime(millis: Long): String {
        val sdf = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
        return sdf.format(Date(millis))
    }

    fun relativeDayLabel(millis: Long, nowMillis: Long = System.currentTimeMillis()): String {
        val dayMs = 1000L * 60L * 60L * 24L
        val days = ((nowMillis - millis) / dayMs).toInt().coerceAtLeast(0)
        return when (days) {
            0 -> "Today"
            1 -> "1 day ago"
            else -> "$days days ago"
        }
    }

    fun formatOffsetDate(sowingMillis: Long, dayOffset: Int): String {
        val cal = Calendar.getInstance().apply {
            timeInMillis = sowingMillis
            add(Calendar.DAY_OF_YEAR, dayOffset)
        }
        return SimpleDateFormat("dd MMM", Locale.getDefault()).format(cal.time)
    }

    fun formatOffsetDateRange(sowingMillis: Long, dayStart: Int, dayEnd: Int): String {
        return "${formatOffsetDate(sowingMillis, dayStart)} – ${formatOffsetDate(sowingMillis, dayEnd)}"
    }

    fun daysSinceSowing(sowingMillis: Long, nowMillis: Long = System.currentTimeMillis()): Int {
        val diff = nowMillis - sowingMillis
        return (diff / (1000L * 60L * 60L * 24L)).toInt()
    }
}
