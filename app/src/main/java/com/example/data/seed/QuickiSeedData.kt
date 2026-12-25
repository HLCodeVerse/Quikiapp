package com.example.data.seed

import com.example.data.model.ServiceType
import com.example.data.model.Vertical

data class SeedStore(
    val id: String,
    val name: String,
    val vertical: Vertical,
    val tagline: String,
    val cuisineOrCategory: String,
    val rating: Double,
    val reviewCount: Int,
    val etaMinutes: Int,
    val distanceKm: Double,
    val costForTwo: Int,
    val vegOnly: Boolean,
    val offerBadge: String,
    val imageKey: String,
    val accentHex: String,
    val address: String,
    val items: List<SeedItem>
)

data class SeedAddOn(val name: String, val price: Int)

data class SeedItem(
    val id: String,
    val name: String,
    val description: String,
    val category: String,
    val unitLabel: String,
    val price: Int,
    val mrp: Int,
    val veg: Boolean,
    val recommended: Boolean,
    val stock: Int,
    val rating: Double,
    val imageKey: String,
    val addOns: List<SeedAddOn> = emptyList()
)

data class SeedProvider(
    val id: String,
    val name: String,
    val serviceType: ServiceType,
    val rating: Double,
    val reviewCount: Int,
    val experienceYears: Int,
    val priceStart: Int,
    val visitingFee: Int,
    val etaMinutes: Int,
    val bio: String,
    val skills: List<String>,
    val accentHex: String
)

data class SeedBanner(
    val id: String,
    val title: String,
    val subtitle: String,
    val ctaLabel: String,
    val vertical: Vertical,
    val badge: String,
    val imageKey: String,
    val accentHex: String,
    val couponCode: String,
    val sortOrder: Int
)

data class SeedCoupon(
    val id: String,
    val code: String,
    val title: String,
    val description: String,
    val discountType: String,
    val discountValue: Int,
    val minOrder: Int,
    val maxDiscount: Int,
    val category: String
)

data class SubcategoryInfo(
    val id: String,
    val label: String,
    val vertical: Vertical,
    val subtitle: String,
    val startingPrice: Int,
    val itemCategories: List<String>,
    val imageKey: String
)

data class ServicePackage(
    val id: String,
    val serviceType: ServiceType,
    val categoryTag: String,
    val name: String,
    val description: String,
    val price: Int,
    val mrp: Int,
    val durationMins: Int,
    val visitingFee: Int = 99,
    val categoryId: String? = null,
    val imageUrl: String? = null,
    val providerIds: List<String> = emptyList()
)

object QuickiSeedData {

    private val foodAddOnsCurry = listOf(
        SeedAddOn("Extra Butter", 25),
        SeedAddOn("Mint Chutney", 15),
        SeedAddOn("Roomali Roti (1 pc)", 35)
    )
    private val foodAddOnsBiryani = listOf(
        SeedAddOn("Burhani Raita", 40),
        SeedAddOn("Double Masala", 30),
        SeedAddOn("Boiled Egg (2 pcs)", 45)
    )
    private val foodAddOnsSouth = listOf(
        SeedAddOn("Extra Ghee", 25),
        SeedAddOn("Coconut Chutney", 20),
        SeedAddOn("Filter Coffee Cup", 45)
    )
    private val foodAddOnsChai = listOf(
        SeedAddOn("Ginger Shot", 15),
        SeedAddOn("Extra Cheese", 30),
        SeedAddOn("Maska Slather", 20)
    )

    // 5 restaurants + 3 grocery stores, 8 items each (64 items total)
    val stores: List<SeedStore> = listOf(
        SeedStore(
            id = "rest_spice_route",
            name = "Spice Route Kitchen",
            vertical = Vertical.FOOD,
            tagline = "Slow-cooked North Indian classics",
            cuisineOrCategory = "North Indian, Tandoor, Curries",
            rating = 4.6,
            reviewCount = 1240,
            etaMinutes = 28,
            distanceKm = 2.1,
            costForTwo = 550,
            vegOnly = false,
            offerBadge = "FLAT ₹100 OFF",
            imageKey = "food_curry",
            accentHex = "#B32B19",
            address = "12th Main Road, Indiranagar, Bengaluru",
            items = listOf(
                SeedItem("sr_1", "Smoked Butter Chicken", "Char-grilled chicken simmered in velvety tomato cashew gravy.", "Mains", "Serves 1-2", 349, 399, false, true, 18, 4.8, "food_curry", foodAddOnsCurry),
                SeedItem("sr_2", "Dal Makhani Reserve", "24-hour slow-simmered black lentils finished with white butter.", "Mains", "Serves 1-2", 269, 299, true, true, 24, 4.7, "food_dal", foodAddOnsCurry),
                SeedItem("sr_3", "Paneer Lababdar", "Cottage cheese cubes tossed in spiced onion-tomato masala.", "Mains", "Serves 1-2", 289, 329, true, false, 20, 4.6, "food_paneer", foodAddOnsCurry),
                SeedItem("sr_4", "Garlic Butter Naan", "Clay-oven leavened bread brushed with roasted garlic butter.", "Breads", "2 pcs", 89, 99, true, true, 50, 4.7, "food_naan"),
                SeedItem("sr_5", "Tandoori Murgh Half", "Smoky yoghurt-marinated half chicken roasted over charcoal.", "Starters", "4 pcs", 319, 359, false, false, 14, 4.6, "food_tandoor", foodAddOnsCurry),
                SeedItem("sr_6", "Malai Paneer Tikka", "Creamy cardamom-spiced cottage cheese skewers.", "Starters", "6 pcs", 279, 319, true, false, 16, 4.5, "food_tikka"),
                SeedItem("sr_7", "Jeera Basmati Rice", "Fragrant aged basmati tempered with roasted cumin seeds.", "Rice", "Serves 1", 159, 179, true, false, 30, 4.4, "food_rice"),
                SeedItem("sr_8", "Saffron Gulab Jamun", "Warm khoya dumplings soaked in rose-cardamom syrup.", "Desserts", "2 pcs", 119, 139, true, false, 25, 4.8, "food_dessert")
            )
        ),
        SeedStore(
            id = "rest_deccan_darbar",
            name = "Deccan Darbar Biryani",
            vertical = Vertical.FOOD,
            tagline = "Hyderabadi dum biryani sealed in brass handis",
            cuisineOrCategory = "Biryani, Mughlai, Kebabs",
            rating = 4.7,
            reviewCount = 2180,
            etaMinutes = 24,
            distanceKm = 1.6,
            costForTwo = 480,
            vegOnly = false,
            offerBadge = "20% OFF",
            imageKey = "food_biryani",
            accentHex = "#993112",
            address = "80 Feet Road, Koramangala, Bengaluru",
            items = listOf(
                SeedItem("dd_1", "Hyderabadi Chicken Dum Biryani", "Layered saffron basmati and tender spiced chicken cooked on dum.", "Biryani", "600g Bowl", 299, 349, false, true, 22, 4.8, "food_biryani", foodAddOnsBiryani),
                SeedItem("dd_2", "Royal Mutton Dum Biryani", "Bone-in slow-braised mutton with crispy barista onions.", "Biryani", "600g Bowl", 419, 469, false, true, 12, 4.8, "food_biryani", foodAddOnsBiryani),
                SeedItem("dd_3", "Subz Nizami Handi Biryani", "Garden vegetables, paneer, and mint sealed in spiced rice.", "Biryani", "550g Bowl", 249, 289, true, false, 20, 4.5, "food_biryani", foodAddOnsBiryani),
                SeedItem("dd_4", "Boneless Chicken 65", "Crisp curry-leaf spiced chicken bites tossed in tangy sauce.", "Starters", "10 pcs", 239, 269, false, true, 19, 4.7, "food_tandoor"),
                SeedItem("dd_5", "Paneer Zafrani Biryani", "Charred paneer tikka layered with aromatic saffron pulao.", "Biryani", "550g Bowl", 279, 319, true, false, 15, 4.6, "food_paneer", foodAddOnsBiryani),
                SeedItem("dd_6", "Galouti Kebab Roll", "Melt-in-mouth spiced skewers wrapped in flaky paratha.", "Rolls", "1 Large Roll", 189, 219, false, false, 18, 4.5, "food_roll"),
                SeedItem("dd_7", "Double Ka Meetha", "Crisp saffron bread pudding topped with rabri and pistachios.", "Desserts", "150g", 139, 159, true, false, 22, 4.6, "food_dessert"),
                SeedItem("dd_8", "Mirchi Ka Salan", "Tangy peanut-sesame chilli curry, the classic biryani partner.", "Sides", "200ml", 79, 99, true, false, 35, 4.4, "food_curry")
            )
        ),
        SeedStore(
            id = "rest_udupi_sagar",
            name = "Udupi Sagar Express",
            vertical = Vertical.FOOD,
            tagline = "Crisp ghee roast dosas & filter kaapi",
            cuisineOrCategory = "South Indian, Pure Veg, Tiffin",
            rating = 4.5,
            reviewCount = 960,
            etaMinutes = 19,
            distanceKm = 0.9,
            costForTwo = 260,
            vegOnly = true,
            offerBadge = "FREE DELIVERY",
            imageKey = "food_dosa",
            accentHex = "#C24A16",
            address = "CMH Road, Ulsoor, Bengaluru",
            items = listOf(
                SeedItem("us_1", "Mysore Masala Ghee Dosa", "Crisp golden dosa smeared with spicy garlic chutney and potato palya.", "Dosas", "1 Large Dosa", 139, 159, true, true, 30, 4.7, "food_dosa", foodAddOnsSouth),
                SeedItem("us_2", "Podi Thatte Idli", "Fluffy plate idlis drenched in nutty gun-powder and warm ghee.", "Idli & Vada", "2 pcs", 109, 129, true, true, 35, 4.8, "food_idli", foodAddOnsSouth),
                SeedItem("us_3", "Crispy Medu Vada Combo", "Two crunchy lentil fritters with piping hot tiffin sambar.", "Idli & Vada", "2 pcs", 95, 110, true, false, 28, 4.5, "food_idli", foodAddOnsSouth),
                SeedItem("us_4", "Rava Onion Roast Dosa", "Lacy semolina crepe studded with green chillies and cumin.", "Dosas", "1 Large Dosa", 149, 169, true, false, 22, 4.6, "food_dosa", foodAddOnsSouth),
                SeedItem("us_5", "Bisi Bele Bath", "Soulful Karnataka lentil rice tempered with cashews and ghee.", "Meals", "400g Bowl", 159, 179, true, false, 20, 4.5, "food_rice"),
                SeedItem("us_6", "Lemon Curry-Leaf Rice", "Zesty tempered rice with roasted peanuts and crisp urad.", "Meals", "350g Bowl", 129, 149, true, false, 24, 4.4, "food_rice"),
                SeedItem("us_7", "Kumbakonam Filter Coffee", "Fresh brass-decoction kaapi frothed with rich farm milk.", "Beverages", "250ml Flask", 99, 119, true, true, 40, 4.9, "food_chai"),
                SeedItem("us_8", "Pineapple Kesari Bath", "Warm saffron semolina halwa loaded with roasted raisins.", "Desserts", "150g", 89, 105, true, false, 26, 4.6, "food_dessert")
            )
        ),
        SeedStore(
            id = "rest_chai_bun",
            name = "Chai & Bun Co.",
            vertical = Vertical.FOOD,
            tagline = "Kulhad chai, bun maska & Mumbai street snacks",
            cuisineOrCategory = "Cafe, Chai, Snacks, Fast Food",
            rating = 4.4,
            reviewCount = 740,
            etaMinutes = 16,
            distanceKm = 0.8,
            costForTwo = 220,
            vegOnly = true,
            offerBadge = "₹50 OFF",
            imageKey = "food_chai",
            accentHex = "#B8561A",
            address = "Church Street, Ashok Nagar, Bengaluru",
            items = listOf(
                SeedItem("cb_1", "Adrak Elaichi Kulhad Chai", "Strong Assam leaf tea brewed with crushed ginger and cardamom.", "Chai", "Flask (2 cups)", 119, 139, true, true, 45, 4.7, "food_chai", foodAddOnsChai),
                SeedItem("cb_2", "Classic Irani Bun Maska", "Pillowy sweet milk bun generously layered with whipped butter.", "Snacks", "1 Bun", 79, 95, true, true, 32, 4.6, "food_chai", foodAddOnsChai),
                SeedItem("cb_3", "Bombay Grilled Sandwich", "Mint-chutney layered cheese toast with spiced potato & beetroot.", "Snacks", "4 triangles", 149, 169, true, true, 24, 4.5, "food_roll", foodAddOnsChai),
                SeedItem("cb_4", "Punjabi Samosa Duo", "Flaky spiced potato turnovers served with tamarind & mint dips.", "Snacks", "2 pcs", 69, 85, true, false, 38, 4.5, "food_roll"),
                SeedItem("cb_5", "Classic Vada Pav", "Mumbai batata vada tucked inside pav with dry garlic chutney.", "Snacks", "2 pcs", 99, 119, true, false, 30, 4.6, "food_roll"),
                SeedItem("cb_6", "Masala Maggi Bowl", "Loaded street-style noodles tossed with peas, corn & butter.", "Bowls", "1 Bowl", 109, 129, true, false, 25, 4.4, "food_rice", foodAddOnsChai),
                SeedItem("cb_7", "Iced Cold Coffee", "Rich espresso-style blended coffee topped with cocoa dust.", "Beverages", "300ml", 139, 159, true, false, 20, 4.6, "food_chai"),
                SeedItem("cb_8", "Warm Walnut Brownie", "Fudgy dark chocolate square with toasted Kashmiri walnuts.", "Desserts", "1 Slice", 129, 149, true, false, 16, 4.7, "food_dessert")
            )
        ),
        SeedStore(
            id = "rest_punjab_grill",
            name = "Punjab Grill House",
            vertical = Vertical.FOOD,
            tagline = "Amritsari kulchas, hearty thalis & rich lassi",
            cuisineOrCategory = "Punjabi, Thalis, Kebabs",
            rating = 4.5,
            reviewCount = 890,
            etaMinutes = 31,
            distanceKm = 2.8,
            costForTwo = 520,
            vegOnly = false,
            offerBadge = "15% OFF",
            imageKey = "food_tandoor",
            accentHex = "#C12F23",
            address = "HSR Layout Sector 2, Bengaluru",
            items = listOf(
                SeedItem("pg_1", "Amritsari Chole Kulche", "Flaky stuffed potato kulcha paired with tangy pindi chole.", "Combos", "2 Kulchas + Chole", 219, 249, true, true, 22, 4.7, "food_naan", foodAddOnsCurry),
                SeedItem("pg_2", "Maharaja Non-Veg Thali", "Butter chicken, dal makhani, jeera rice, 2 butter naans & sweet.", "Thalis", "Full Meal", 379, 429, false, true, 14, 4.8, "food_curry"),
                SeedItem("pg_3", "Homestyle Veg Thali", "Paneer butter masala, rajma, pulao, 2 rotis, raita & jamun.", "Thalis", "Full Meal", 299, 349, true, false, 18, 4.6, "food_paneer"),
                SeedItem("pg_4", "Sarson Da Saag Combo", "Winter mustard greens curry served with makki di roti & jaggery.", "Combos", "2 Rotis + Saag", 249, 279, true, false, 12, 4.5, "food_dal"),
                SeedItem("pg_5", "Chicken Seekh Kebab", "Juicy minced chicken skewers spiced with green chilli & mint.", "Starters", "6 pcs", 289, 329, false, false, 16, 4.6, "food_tandoor"),
                SeedItem("pg_6", "Kadai Paneer", "Bell peppers and paneer tossed in freshly pounded coriander masala.", "Mains", "Serves 1-2", 269, 309, true, false, 20, 4.5, "food_paneer", foodAddOnsCurry),
                SeedItem("pg_7", "Mango Malai Lassi", "Thick churned yoghurt blended with Alphonso mango pulp.", "Beverages", "350ml", 119, 139, true, true, 30, 4.8, "food_chai"),
                SeedItem("pg_8", "Moong Dal Halwa", "Rich ghee-roasted lentil dessert garnished with slivered almonds.", "Desserts", "150g", 149, 169, true, false, 15, 4.7, "food_dessert")
            )
        ),
        // --- 3 GROCERY STORES ---
        SeedStore(
            id = "groc_freshbasket",
            name = "FreshBasket Express",
            vertical = Vertical.GROCERY,
            tagline = "Farm-fresh fruits, vegetables & dairy in 12 mins",
            cuisineOrCategory = "Fruits, Vegetables, Dairy",
            rating = 4.7,
            reviewCount = 3120,
            etaMinutes = 12,
            distanceKm = 0.7,
            costForTwo = 400,
            vegOnly = true,
            offerBadge = "UP TO 30% OFF",
            imageKey = "groc_fresh",
            accentHex = "#0B7A43",
            address = "Indiranagar Dark Store #4, Bengaluru",
            items = listOf(
                SeedItem("fb_1", "Farm Fresh Tomatoes", "Plump vine-ripened red hybrid tomatoes.", "Vegetables", "500 g", 28, 40, true, true, 35, 4.7, "groc_veg"),
                SeedItem("fb_2", "Baby Spinach (Palak)", "Triple-washed crisp tender green spinach bunch.", "Vegetables", "250 g", 22, 32, true, false, 24, 4.6, "groc_veg"),
                SeedItem("fb_3", "Alphonso Mangoes", "Naturally ripened sweet Ratnagiri mangoes.", "Fruits", "1 kg (4 pcs)", 249, 320, true, true, 12, 4.9, "groc_fruit"),
                SeedItem("fb_4", "Robusta Bananas", "Energy-rich ripe golden bananas for breakfast.", "Fruits", "6 pcs", 39, 48, true, false, 40, 4.5, "groc_fruit"),
                SeedItem("fb_5", "A2 Cow Full Cream Milk", "Unprocessed fresh morning dairy milk pouch.", "Dairy", "500 ml", 38, 42, true, true, 28, 4.8, "groc_dairy"),
                SeedItem("fb_6", "Malai Fresh Paneer", "Soft preservative-free cottage cheese block.", "Dairy", "200 g", 89, 105, true, true, 15, 4.8, "groc_dairy"),
                SeedItem("fb_7", "Greek Set Curd", "Thick creamy high-protein plain dahi cup.", "Dairy", "400 g", 65, 75, true, false, 20, 4.6, "groc_dairy"),
                SeedItem("fb_8", "Whole Wheat Brown Bread", "Soft multigrain sandwich loaf baked this morning.", "Bakery", "400 g", 49, 55, true, false, 18, 4.5, "groc_bakery")
            )
        ),
        SeedStore(
            id = "groc_dailymart",
            name = "DailyMart Greens",
            vertical = Vertical.GROCERY,
            tagline = "Staples, pantry essentials & snacks delivered fast",
            cuisineOrCategory = "Atta, Rice, Oil, Snacks",
            rating = 4.5,
            reviewCount = 1840,
            etaMinutes = 15,
            distanceKm = 1.1,
            costForTwo = 550,
            vegOnly = true,
            offerBadge = "FREE DELIVERY",
            imageKey = "groc_pantry",
            accentHex = "#0E6B3C",
            address = "Domlur Layout Hub, Bengaluru",
            items = listOf(
                SeedItem("dm_1", "Chakki Fresh Atta", "Stone-ground whole wheat flour for soft rotis.", "Staples", "5 kg", 245, 295, true, true, 20, 4.7, "groc_pantry"),
                SeedItem("dm_2", "Royal Basmati Rice", "Extra-long aged grain ideal for biryani & pulao.", "Staples", "1 kg", 149, 195, true, true, 22, 4.8, "groc_pantry"),
                SeedItem("dm_3", "Cold-Pressed Mustard Oil", "Pungent kachi ghani cooking oil in sealed bottle.", "Staples", "1 L", 179, 215, true, false, 14, 4.6, "groc_pantry"),
                SeedItem("dm_4", "Organic Toor Dal", "Unpolished protein-rich yellow pigeon peas.", "Staples", "1 kg", 168, 199, true, false, 19, 4.5, "groc_pantry"),
                SeedItem("dm_5", "Masala Roasted Makhana", "Crunchy fox nuts tossed in tangy chaat spice.", "Snacks", "80 g", 119, 149, true, true, 25, 4.7, "groc_snack"),
                SeedItem("dm_6", "Classic Salted Kettle Chips", "Thick-cut crispy potato chips with sea salt.", "Snacks", "120 g", 49, 60, true, false, 30, 4.5, "groc_snack"),
                SeedItem("dm_7", "Assam Gold Leaf Tea", "Bold aromatic loose CTC chai leaves.", "Beverages", "500 g", 239, 275, true, true, 16, 4.8, "groc_bev"),
                SeedItem("dm_8", "Instant Cold Brew Jar", "Smooth medium-roast chicory-free coffee crystals.", "Beverages", "100 g", 199, 240, true, false, 12, 4.6, "groc_bev")
            )
        ),
        SeedStore(
            id = "groc_kiranaclub",
            name = "Kirana Club Superstore",
            vertical = Vertical.GROCERY,
            tagline = "Your neighbourhood superstore for household needs",
            cuisineOrCategory = "Beverages, Care, Household",
            rating = 4.6,
            reviewCount = 1120,
            etaMinutes = 18,
            distanceKm = 1.4,
            costForTwo = 450,
            vegOnly = true,
            offerBadge = "FLAT ₹50 OFF",
            imageKey = "groc_home",
            accentHex = "#12844A",
            address = "Ulsoor Bazaar Main Road, Bengaluru",
            items = listOf(
                SeedItem("kc_1", "Raw Wildflower Honey", "Pure unheated Himalayan blossom honey jar.", "Breakfast", "500 g", 259, 310, true, true, 14, 4.8, "groc_pantry"),
                SeedItem("kc_2", "Crunchy Peanut Butter", "High-protein unsweetened roasted peanut spread.", "Breakfast", "350 g", 189, 229, true, true, 18, 4.7, "groc_pantry"),
                SeedItem("kc_3", "Tender Coconut Water", "Naturally hydrating chilled green coconut drink.", "Beverages", "4 x 200 ml", 149, 180, true, true, 24, 4.8, "groc_bev"),
                SeedItem("kc_4", "Sparkling Nimbu Soda", "Refreshing lime-mint fizzy glass bottles.", "Beverages", "4 x 250 ml", 99, 120, true, false, 20, 4.5, "groc_bev"),
                SeedItem("kc_5", "Liquid Laundry Detergent", "Gentle enzyme wash for front & top loaders.", "Household", "1 L", 219, 265, true, false, 16, 4.6, "groc_home"),
                SeedItem("kc_6", "Lemon Dishwash Gel", "Tough grease-cutting sparkle gel with lime oil.", "Household", "500 ml", 109, 129, true, false, 26, 4.5, "groc_home"),
                SeedItem("kc_7", "Bamboo Kitchen Towels", "2-ply absorbent eco-friendly paper towel rolls.", "Household", "2 Rolls", 139, 165, true, false, 22, 4.4, "groc_home"),
                SeedItem("kc_8", "Dark Chocolate Oats", "Wholegrain breakfast oats with cocoa & almonds.", "Breakfast", "400 g", 175, 210, true, false, 15, 4.7, "groc_snack")
            )
        )
    )

    // 6 service types x 2 providers each (12 total providers)
    val providers: List<SeedProvider> = listOf(
        SeedProvider("prov_elec_1", "Rajesh Sharma", ServiceType.ELECTRICIAN, 4.8, 342, 9, 199, 79, 35, "Certified domestic electrician specializing in MCB panels, ceiling fans, inverter wiring & smart switches.", listOf("Fan Install", "MCB & Wiring", "Inverter Setup", "Switchboard"), "#E23744"),
        SeedProvider("prov_elec_2", "Vikram Nair", ServiceType.ELECTRICIAN, 4.6, 218, 6, 179, 69, 40, "Fast troubleshooting for power trips, LED lighting, geyser points & earthing checks.", listOf("Fault Check", "Light Fitting", "Geyser Point"), "#B81D2B"),

        SeedProvider("prov_plum_1", "Suresh Yadav", ServiceType.PLUMBER, 4.7, 290, 11, 219, 79, 38, "Leak detection, mixer tap upgrades, flush tank repairs and kitchen sink unblocking with warranty.", listOf("Tap Repair", "Leak Fix", "Drain Unclog", "Bath Fitting"), "#1D70B8"),
        SeedProvider("prov_plum_2", "Manoj Verma", ServiceType.PLUMBER, 4.5, 174, 7, 189, 69, 45, "Reliable residential plumbing, overhead tank valves, and bathroom accessory installation.", listOf("Pipe Joint", "Flush Repair", "Shower Fix"), "#165C99"),

        SeedProvider("prov_ac_1", "Arjun Kulkarni", ServiceType.AC_REPAIR, 4.9, 412, 8, 399, 99, 45, "Split & window AC jet-pump deep cleaning, gas top-up, PCB diagnostics and cooling optimization.", listOf("Foam Jet Clean", "Gas Refill", "Install/Uninstall", "PCB Repair"), "#0B8691"),
        SeedProvider("prov_ac_2", "Imran Shaikh", ServiceType.AC_REPAIR, 4.6, 256, 5, 349, 99, 50, "Quick cooling restoration, drain pipe leak fix, and stabilizer check for all major AC brands.", listOf("Cooling Fix", "Water Leak", "Filter Clean"), "#086A73"),

        SeedProvider("prov_salon_1", "Priya Menon", ServiceType.SALON, 4.9, 520, 7, 499, 49, 40, "Salon-grade hygiene at home: haircuts, organic facials, threading, waxing & festive glam makeup.", listOf("Haircut", "Cleanup & Facial", "Waxing", "Manicure"), "#C2407A"),
        SeedProvider("prov_salon_2", "Kabir Arora", ServiceType.SALON, 4.7, 289, 6, 299, 49, 35, "Precision men's haircut, beard sculpting, head massage & express detan grooming.", listOf("Men's Haircut", "Beard Trim", "Head Massage", "Detan"), "#A33365"),

        SeedProvider("prov_clean_1", "Ananya Das", ServiceType.CLEANING, 4.8, 384, 5, 599, 0, 60, "Eco-safe deep home sanitization for kitchens, bathrooms, sofas & move-in apartments.", listOf("Deep Clean", "Bath Shine", "Kitchen Degrease", "Sofa Wash"), "#0B7A43"),
        SeedProvider("prov_clean_2", "Deepak Joshi", ServiceType.CLEANING, 4.6, 198, 4, 449, 0, 55, "Balcony pressure wash, floor scrubbing, chimney cleaning & mattress vacuuming.", listOf("Floor Scrub", "Chimney Clean", "Balcony Wash"), "#085F34"),

        SeedProvider("prov_pandit_1", "Acharya Pt. Ramesh", ServiceType.PANDIT, 4.9, 310, 18, 1100, 0, 90, "Vedic scholar conducting Griha Pravesh, Satyanarayan Katha, Ganesh Puja & Vastu Shanti with samagri guidance.", listOf("Griha Pravesh", "Satyanarayan Puja", "Vastu Shanti", "Havan"), "#C76B10"),
        SeedProvider("prov_pandit_2", "Pt. Subramanya Shastri", ServiceType.PANDIT, 4.8, 224, 14, 999, 0, 90, "Experienced priest fluent in Hindi, Sanskrit, Kannada & English for naming ceremonies and office pujas.", listOf("Ganesh Puja", "Office Opening", "Naming Ceremony"), "#A4550A")
    )

    // 3 hero banners
    val banners: List<SeedBanner> = listOf(
        SeedBanner(
            id = "banner_food",
            title = "Craving Biryani?",
            subtitle = "₹100 off your first hot feast • Delivered in 25 mins",
            ctaLabel = "Order Food",
            vertical = Vertical.FOOD,
            badge = "FLAT ₹100 OFF",
            imageKey = "banner_food",
            accentHex = "#E23744",
            couponCode = "FIRST100",
            sortOrder = 0
        ),
        SeedBanner(
            id = "banner_grocery",
            title = "Fresh in 12 mins",
            subtitle = "Farm produce, A2 dairy & pantry staples at MRP",
            ctaLabel = "Shop Grocery",
            vertical = Vertical.GROCERY,
            badge = "FREE > ₹299",
            imageKey = "banner_grocery",
            accentHex = "#0C831F",
            couponCode = "QUICKI50",
            sortOrder = 1
        ),
        SeedBanner(
            id = "banner_services",
            title = "Home Care & Repairs",
            subtitle = "Verified electricians, AC technicians & cleaners",
            ctaLabel = "Book Pro",
            vertical = Vertical.SERVICES,
            badge = "4.8★ RATED",
            imageKey = "banner_services",
            accentHex = "#0C831F",
            couponCode = "",
            sortOrder = 2
        )
    )

    // 2 promo coupons
    val coupons: List<SeedCoupon> = listOf(
        SeedCoupon(
            id = "coupon_quicki50",
            code = "QUICKI50",
            title = "Flat ₹50 Off",
            description = "Save ₹50 on food & grocery orders above ₹199",
            discountType = "FLAT",
            discountValue = 50,
            minOrder = 199,
            maxDiscount = 50,
            category = "ALL"
        ),
        SeedCoupon(
            id = "coupon_first100",
            code = "FIRST100",
            title = "25% Off up to ₹100",
            description = "Special discount on delicious orders above ₹249",
            discountType = "PERCENT",
            discountValue = 25,
            minOrder = 249,
            maxDiscount = 100,
            category = "ALL"
        )
    )

    val foodSubcategories: List<SubcategoryInfo> = listOf(
        SubcategoryInfo("biryani", "Biryani", Vertical.FOOD, "Hyderabadi & dum bowls", 249, listOf("Biryani"), "food_biryani"),
        SubcategoryInfo("north_indian", "North Indian", Vertical.FOOD, "Curries, naans & tandoor", 89, listOf("Mains", "Breads", "Starters", "Rice"), "food_curry"),
        SubcategoryInfo("south_indian", "South Indian", Vertical.FOOD, "Ghee dosas, idlis & tiffin", 89, listOf("Dosas", "Idli & Vada", "Meals"), "food_dosa"),
        SubcategoryInfo("chai_snacks", "Chai & Snacks", Vertical.FOOD, "Kulhad chai, rolls & cafes", 69, listOf("Chai", "Snacks", "Bowls", "Rolls", "Beverages", "Sides"), "food_chai"),
        SubcategoryInfo("thalis", "Thalis & Combos", Vertical.FOOD, "Complete hearty meals", 219, listOf("Thalis", "Combos"), "food_paneer"),
        SubcategoryInfo("desserts", "Desserts", Vertical.FOOD, "Gulab jamun, halwa & sweets", 89, listOf("Desserts"), "food_dessert")
    )

    val grocerySubcategories: List<SubcategoryInfo> = listOf(
        SubcategoryInfo("vegetables", "Vegetables", Vertical.GROCERY, "Farm-fresh daily greens", 22, listOf("Vegetables"), "groc_veg"),
        SubcategoryInfo("fruits", "Fruits", Vertical.GROCERY, "Seasonal & juicy picks", 39, listOf("Fruits"), "groc_fruit"),
        SubcategoryInfo("dairy_bakery", "Dairy & Bread", Vertical.GROCERY, "A2 milk, paneer & loaves", 38, listOf("Dairy", "Bakery"), "groc_dairy"),
        SubcategoryInfo("staples", "Staples", Vertical.GROCERY, "Atta, rice, oil & dals", 149, listOf("Staples"), "groc_pantry"),
        SubcategoryInfo("snacks_breakfast", "Snacks & Breakfast", Vertical.GROCERY, "Chips, honey & oats", 49, listOf("Snacks", "Breakfast"), "groc_snack"),
        SubcategoryInfo("beverages", "Beverages", Vertical.GROCERY, "Tea, coffee & coconut water", 99, listOf("Beverages"), "groc_bev"),
        SubcategoryInfo("household", "Household", Vertical.GROCERY, "Detergents, gels & rolls", 109, listOf("Household"), "groc_home")
    )

    fun subcategoriesFor(vertical: Vertical): List<SubcategoryInfo> = when (vertical) {
        Vertical.FOOD -> foodSubcategories
        Vertical.GROCERY -> grocerySubcategories
        Vertical.SERVICES -> emptyList()
    }

    val servicePackages: List<ServicePackage> = listOf(
        // Electrician
        ServicePackage("pkg_elec_fan", ServiceType.ELECTRICIAN, "Fans & Lights", "Ceiling Fan Installation", "Standard or BLDC ceiling fan assembly, mounting & regulator check.", 199, 249, 45),
        ServicePackage("pkg_elec_mcb", ServiceType.ELECTRICIAN, "MCB & Wiring", "MCB Trip & Fault Repair", "Short-circuit tracing, breaker replacement & load balancing.", 249, 299, 40),
        ServicePackage("pkg_elec_switch", ServiceType.ELECTRICIAN, "Switchboard", "Switchboard & Socket Repair", "Replace burnt modular switches, 16A geyser socket or dimmer.", 179, 229, 30),
        ServicePackage("pkg_elec_inverter", ServiceType.ELECTRICIAN, "Backup Power", "Inverter & Battery Setup", "Complete single/double battery inverter wiring and load test.", 499, 649, 75),

        // Plumber
        ServicePackage("pkg_plum_tap", ServiceType.PLUMBER, "Taps & Mixers", "Tap & Mixer Repair / Replace", "Washer replacement, spindle fix or new basin mixer installation.", 189, 249, 35),
        ServicePackage("pkg_plum_leak", ServiceType.PLUMBER, "Leak & Pipes", "Concealed Pipe & Joint Leak Fix", "Pressure testing, sealant & elbow joint repair under sinks.", 299, 379, 50),
        ServicePackage("pkg_plum_drain", ServiceType.PLUMBER, "Blockage", "Kitchen / Washbasin Unclog", "High-pressure drain snake cleaning for slow or blocked drains.", 249, 319, 40),
        ServicePackage("pkg_plum_flush", ServiceType.PLUMBER, "Bathroom", "Flush Tank & Cistern Overhaul", "Internal siphon kit adjustment or replacement with leak check.", 269, 349, 45),

        // AC Repair
        ServicePackage("pkg_ac_foam", ServiceType.AC_REPAIR, "AC Service", "Foam-Jet AC Deep Service", "Indoor coil high-pressure wash, drain flush, outdoor condenser clean.", 399, 549, 60),
        ServicePackage("pkg_ac_gas", ServiceType.AC_REPAIR, "Cooling & Gas", "Split AC Gas Refill (Full)", "Nitrogen leak test, vacuuming & R32/R410A refrigerant top-up.", 1499, 1899, 90),
        ServicePackage("pkg_ac_leak", ServiceType.AC_REPAIR, "Diagnostics", "AC Water Leakage & Cooling Fix", "Drain tray unclogging, thermostat & capacitor health test.", 349, 449, 45),
        ServicePackage("pkg_ac_install", ServiceType.AC_REPAIR, "Install", "Split AC Standard Installation", "Indoor/outdoor mounting, copper flare connection & vacuum check.", 1199, 1499, 120),

        // Salon
        ServicePackage("pkg_salon_women", ServiceType.SALON, "Hair & Face", "Haircut + Organic Glow Facial", "Layered trim, blow-dry & botanical fruit cleanup at home.", 499, 699, 75),
        ServicePackage("pkg_salon_men", ServiceType.SALON, "Men's Groom", "Precision Haircut + Beard Trim", "Fade or classic scissor cut, beard shaping & relaxing head massage.", 299, 399, 45),
        ServicePackage("pkg_salon_wax", ServiceType.SALON, "Care & Wax", "Full Arms & Underarms Waxing", "Rica honey wax session with soothing aloe after-care gel.", 449, 599, 50),
        ServicePackage("pkg_salon_spa", ServiceType.SALON, "Detan & Spa", "Champi Head Massage + Detan", "Warm aromatic oil massage followed by instant skin brightening pack.", 349, 449, 45),

        // Cleaning
        ServicePackage("pkg_clean_home", ServiceType.CLEANING, "Full Home", "1BHK Express Deep Sanitization", "Floor scrubbing, cobweb removal, glass & cabinet exterior wipe.", 599, 799, 120),
        ServicePackage("pkg_clean_bath", ServiceType.CLEANING, "Bathroom", "Twin Bathroom Descale & Shine", "Hard-water tile descaling, grout scrub & disinfectant steam.", 449, 599, 75),
        ServicePackage("pkg_clean_kitchen", ServiceType.CLEANING, "Kitchen", "Kitchen Grease & Chimney Clean", "Blower degrease, stove hob polish & tiled backsplash wash.", 499, 649, 90),
        ServicePackage("pkg_clean_sofa", ServiceType.CLEANING, "Upholstery", "5-Seater Sofa Shampoo & Vac", "Deep suction dust extraction & fabric-safe foam shampoo.", 549, 699, 75),

        // Pandit
        ServicePackage("pkg_pandit_griha", ServiceType.PANDIT, "Home Rituals", "Griha Pravesh Puja & Vastu", "Complete 2-hour Vedic housewarming ceremony with sankalp & aarti.", 1100, 1400, 120),
        ServicePackage("pkg_pandit_satya", ServiceType.PANDIT, "Katha & Puja", "Satyanarayan Katha & Prasad Vidhi", "Traditional katha recitation, kalash sthapana & havan samagri list.", 999, 1250, 105),
        ServicePackage("pkg_pandit_ganesh", ServiceType.PANDIT, "Blessings", "Ganesh Puja & Office Opening", "Auspicious muhurat puja for new beginnings, shops & startups.", 899, 1100, 75),
        ServicePackage("pkg_pandit_havan", ServiceType.PANDIT, "Havan", "Navagraha Shanti & Havan", "Sacred fire ritual for peace, health & family prosperity.", 1299, 1599, 120)
    )

    fun packagesForService(type: ServiceType): List<ServicePackage> =
        servicePackages.filter { it.serviceType == type }
}
