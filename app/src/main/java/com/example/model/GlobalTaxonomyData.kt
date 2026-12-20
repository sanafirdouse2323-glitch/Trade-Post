package com.example.model

/**
 * Extended, country-neutral classifieds taxonomy datasets merged into [MarketplaceCategories].
 *
 * Regional wording from source lists (e.g., "UK Holiday Accommodation", "MOT Testing",
 * "Estate Agents", "Car Boot Sales") is normalized to global names while preserving local
 * terminology via `regionalLabels` and [searchAliases].
 */
object GlobalTaxonomyData {

    val carMakes: List<String> = listOf(
        "Abarth", "AC", "Aixam", "Alfa Romeo", "Aston Martin", "Audi", "Austin", "Bedford",
        "Bentley", "BMW", "BYD", "Cadillac", "Caterham", "Chevrolet", "Chrysler", "Citroen",
        "Corvette", "Dacia", "Daewoo", "DAF Trucks", "Daihatsu", "Daimler", "Dodge", "DS",
        "Ferrari", "Fiat", "Ford", "Great Wall", "Honda", "Hyundai", "Infiniti", "Isuzu",
        "Iveco", "Jaguar", "Jeep", "Jensen", "Kia", "Lamborghini", "Lancia", "Land Rover",
        "Lexus", "Lotus", "Maserati", "Mazda", "McLaren", "Mercedes-Benz", "MG", "Mini",
        "Mitsubishi", "Morgan", "Nissan", "Peugeot", "Porsche", "Renault", "Rolls-Royce",
        "Rover", "Saab", "Seat", "Skoda", "Smart", "SsangYong", "Subaru", "Tesla", "Toyota",
        "TVR", "Vauxhall", "Volkswagen", "Volvo", "Westfield", "Other Car"
    )

    val motorcycleMakes: List<String> = listOf(
        "Adiva", "Adly", "Aeon", "AJP", "AJS", "Apache", "Aprilia", "Ariel", "Artisan", "ATK",
        "Benelli", "Beta", "BMW", "BSA", "Buell", "Cagiva", "Can-Am", "CCM", "CFMOTO", "Ducati",
        "Fantic", "Gas Gas", "Gilera", "Harley-Davidson", "Honda", "Husqvarna", "Indian",
        "Kawasaki", "KTM", "Lambretta", "Motorini", "Royal Enfield", "Scomadi", "Sherco",
        "Sinnis", "Stomp", "Suzuki", "SYM", "Triumph", "Vespa", "Yamaha", "Zero", "Zontes",
        "Other Motorcycle"
    )

    val dogBreeds: List<String> = listOf(
        "Mixed Breed", "American Bully", "Beagle", "Bichon Frise", "Border Collie",
        "Border Terrier", "Boston Terrier", "Boxer", "Bullmastiff", "Cane Corso",
        "Cavalier King Charles Spaniel", "Cavapoo", "Chihuahua", "Chorkie", "Chow Chow",
        "Cockapoo", "Cocker Spaniel", "Dachshund", "Dalmatian", "Dobermann",
        "Dogue de Bordeaux", "English Bulldog", "English Bull Terrier", "English Setter",
        "English Springer Spaniel", "French Bulldog", "German Shepherd", "Golden Retriever",
        "Great Dane", "Greyhound", "Jack Russell", "Labradoodle", "Labrador Retriever",
        "Lhasa Apso", "Lurcher", "Maltese", "Maltipoo", "Mastiff", "Miniature Dachshund",
        "Patterdale Terrier", "Pomeranian", "Pug", "Rottweiler", "Shar Pei", "Shih Tzu",
        "Siberian Husky", "Staffordshire Bull Terrier", "Whippet", "Yorkshire Terrier",
        "Other Breed"
    )

    val catBreeds: List<String> = listOf(
        "Aegean", "American Shorthair", "Bengal", "Bombay", "British Longhair",
        "British Shorthair", "Burmese", "Cornish Rex", "European Shorthair", "Exotic",
        "Maine Coon", "Mixed Breed", "Ojos Azules", "Oriental Bicolour", "Persian", "Ragdoll",
        "Russian Black", "Russian Blue", "Savannah", "Scottish Fold", "Siamese", "Siberian",
        "Sphynx", "Turkish Angora", "Other Breed"
    )

    val birdTypes: List<String> = listOf(
        "Birds of Prey", "Budgies", "Caiques", "Canaries", "Cockatiels", "Doves", "Finches",
        "Lovebirds", "Parrots", "Pigeons", "Pionus", "Rosellas", "Other Birds"
    )

    // Appliances (under Home & Personal Items > Home Appliances & Kitchen)
    val applianceLevel3: List<CategoryLevel3> = listOf(
        CategoryLevel3("Refrigerators & Washing Machines"),
        CategoryLevel3("Dishwashers"),
        CategoryLevel3("Fridge Freezers & Chest Freezers"),
        CategoryLevel3("Ovens, Hobs & Cookers"),
        CategoryLevel3("Tumble Dryers"),
        CategoryLevel3("Washer Dryers"),
        CategoryLevel3("Washing Machines"),
        CategoryLevel3("Air Conditioners & Fans"),
        CategoryLevel3(
            "Home Appliances",
            level4 = listOf(
                "Air Conditioners & Fans",
                "Air Purifiers & Dehumidifiers",
                "Heating, Heaters & Fires",
                "Vacuum Cleaners",
                "Other Home Appliances"
            )
        ),
        CategoryLevel3(
            "Small Kitchen Appliances",
            level4 = listOf(
                "Blenders, Processors & Mixers",
                "Coffee Machines",
                "Food & Drink Makers",
                "Kettles & Toasters",
                "Microwave Ovens",
                "Other Small Appliances"
            )
        ),
        CategoryLevel3("Kitchen Appliances & Cookware"),
        CategoryLevel3("Health & Beauty Appliances"),
        CategoryLevel3("Water Purifiers & Home Maintenance"),
        CategoryLevel3("Other Appliances")
    )

    // Baby & Kids (under Home & Personal Items > Baby, Kids & Maternity)
    val babyKidsLevel3: List<CategoryLevel3> = listOf(
        CategoryLevel3("Strollers & Car Seats", regionalLabels = mapOf("GB" to "Prams, Buggies & Car Seats")),
        CategoryLevel3("Nursery & Cribs", regionalLabels = mapOf("GB" to "Cots & Nursery")),
        CategoryLevel3("Baby & Children's Clothes"),
        CategoryLevel3("Baby Feeding Equipment"),
        CategoryLevel3("Bouncers, Rockers & Swings"),
        CategoryLevel3("Car Seats & Baby Carriers"),
        CategoryLevel3("Kids Clothes, Shoes & Accessories"),
        CategoryLevel3("Kids Clothing & Toys"),
        CategoryLevel3("Outdoor Toys"),
        CategoryLevel3("Toys & Play"),
        CategoryLevel3("Maternity & Feeding"),
        CategoryLevel3("Other Baby & Kids")
    )

    // Women's Clothing detailed Level 4
    val womensClothingLevel4: List<String> = listOf(
        "Bundles", "Coats & Jackets", "Dresses", "Hoodies, Tracksuits & Sweatshirts",
        "Jeans", "Jumpers & Cardigans", "Jumpsuits & Playsuits", "Leggings & Jeggings",
        "Maternity Clothes", "Shorts", "Skirts", "Sportswear & Activewear",
        "Swimwear & Bathing Suits", "Tops & Shirts", "T-Shirts", "Trousers",
        "Workwear & Safety Wear", "Other Women's Clothing"
    )

    // Furniture, Home & Garden
    val furnitureLevel3: List<CategoryLevel3> = listOf(
        CategoryLevel3(
            "Sofas & Living Room",
            level4 = listOf(
                "Chairs, Stools & Seating",
                "Dining Tables & Chairs",
                "Sofas, Armchairs & Suites",
                "Other Living Furniture"
            )
        ),
        CategoryLevel3("Dining Tables & Chairs"),
        CategoryLevel3(
            "Beds, Mattresses & Wardrobes",
            level4 = listOf(
                "Bedding & Bed Linen",
                "Beds & Mattresses",
                "Wardrobes, Shelving & Storage"
            )
        ),
        CategoryLevel3("Bathroom Fixtures"),
        CategoryLevel3("Carpets, Rugs & Flooring"),
        CategoryLevel3("Curtains & Blinds"),
        CategoryLevel3("Doors & Windows"),
        CategoryLevel3("Kitchenware & Accessories"),
        CategoryLevel3("Lighting & Lamps"),
        CategoryLevel3("Tiles & Surfaces"),
        CategoryLevel3("Carpets, Mirrors & Interior Decor"),
        CategoryLevel3("Other Home & Decor")
    )

    val gardenLevel3: List<CategoryLevel3> = listOf(
        CategoryLevel3("Outdoor Furniture"),
        CategoryLevel3("Barbeques & Grills"),
        CategoryLevel3("Firewood, Fuel & Logs"),
        CategoryLevel3(
            "Garden Building & Decoration",
            level4 = listOf(
                "Fences",
                "Garden Ornaments & Pots",
                "Gates",
                "Plants & Flowers",
                "Slabs & Paving",
                "Other Garden Structures"
            )
        ),
        CategoryLevel3("Gazebos & Awnings"),
        CategoryLevel3("Hot Tubs & Outdoor Spas"),
        CategoryLevel3("Lawnmowers & Trimmers"),
        CategoryLevel3("Plants & Pots"),
        CategoryLevel3("Solar Panel Supplies & Renewables"),
        CategoryLevel3("Gardening Tools"),
        CategoryLevel3("Other Garden & Patio")
    )

    val healthAndBeautyLevel3: List<CategoryLevel3> = listOf(
        CategoryLevel3("Bath & Body Care"),
        CategoryLevel3("Diet & Nutrition Products"),
        CategoryLevel3("Facial & Skin Care"),
        CategoryLevel3("Fragrances & Perfumes"),
        CategoryLevel3("Hair Care & Styling"),
        CategoryLevel3("Health Care & Wellbeing"),
        CategoryLevel3("Makeup & Cosmetics"),
        CategoryLevel3("Manicure & Pedicure"),
        CategoryLevel3("Massage Equipment"),
        CategoryLevel3("Mobility, Disability & Medical"),
        CategoryLevel3("Shaving & Hair Removal"),
        CategoryLevel3("Vision & Eye Care")
    )

    val diyToolsLevel3: List<CategoryLevel3> = listOf(
        CategoryLevel3("Building Materials"),
        CategoryLevel3("Hand Tools"),
        CategoryLevel3("Ladders, Trestles & Scaffolding"),
        CategoryLevel3("Plumbing & Heating Supplies"),
        CategoryLevel3("Power Tools"),
        CategoryLevel3("Screws, Fasteners & Fixings"),
        CategoryLevel3("Tool Storage & Workbenches"),
        CategoryLevel3("Wood & Timber")
    )

    // Electronics expansions
    val phonesLevel3: List<CategoryLevel3> = listOf(
        CategoryLevel3("Phones", level4 = listOf("Apple iPhone", "Samsung Galaxy", "Google Pixel", "Other Smartphones")),
        CategoryLevel3("Tablets", level4 = listOf("Apple iPad", "Android Tablets", "E-Readers")),
        CategoryLevel3("Smartwatches & Wearables"),
        CategoryLevel3("Home & Business Phones"),
        CategoryLevel3("Radio & Two-Way Communication", level4 = listOf("Two-Way Radios", "Ham Radio Equipment")),
        CategoryLevel3("Refurbished & Warranty Phones"),
        CategoryLevel3("Electronics Repair / Service", legacyCategoryOverride = ListingCategory.SERVICES)
    )

    val audioVideoLevel3: List<CategoryLevel3> = listOf(
        CategoryLevel3("Televisions"),
        CategoryLevel3("TV / DVD Accessories & Stands"),
        CategoryLevel3("DVD / Blu-Ray Players & Recorders"),
        CategoryLevel3("Satellite & Cable Equipment"),
        CategoryLevel3("Home Theater & Soundbars"),
        CategoryLevel3("Speakers, Amplifiers & Karaoke"),
        CategoryLevel3("AM/FM & Digital Radios"),
        CategoryLevel3("Audio Amps & Receivers"),
        CategoryLevel3("Headphones, Earbuds & AirPods"),
        CategoryLevel3("Microphones"),
        CategoryLevel3("Record Players & Turntables"),
        CategoryLevel3("Stereo & Hi-Fi Systems"),
        CategoryLevel3("Other Audio & Video")
    )

    val computersLevel3: List<CategoryLevel3> = listOf(
        CategoryLevel3("Laptops & Notebooks", level4 = listOf("Apple MacBook", "Windows Laptops", "Chromebooks & Ultrabooks")),
        CategoryLevel3("Tablets & iPads", level4 = listOf("iPad / iPad Pro / Air / Mini", "eBooks & eReaders", "Android Tablets")),
        CategoryLevel3("Desktops & PCs"),
        CategoryLevel3("Monitors & Displays", level4 = listOf("Monitors", "Projectors")),
        CategoryLevel3("Printers & Scanners"),
        CategoryLevel3("Keyboards, Mice & Input Devices"),
        CategoryLevel3("Laptop Accessories"),
        CategoryLevel3("Motherboards, CPUs & Memory"),
        CategoryLevel3("Networking & PC Components"),
        CategoryLevel3("Computer Software")
    )

    val camerasLevel3: List<CategoryLevel3> = listOf(
        CategoryLevel3("DSLR & Mirrorless Cameras"),
        CategoryLevel3("Digital Cameras"),
        CategoryLevel3("Film Cameras"),
        CategoryLevel3("Camcorders & Video Cameras"),
        CategoryLevel3("Action Cameras & Drones"),
        CategoryLevel3("Binoculars & Telescopes", level4 = listOf("Binoculars & Scopes", "Telescopes")),
        CategoryLevel3("Camera Lenses"),
        CategoryLevel3("Camera Tripods & Stands"),
        CategoryLevel3("Surveillance & Security Cameras"),
        CategoryLevel3("Lenses, Tripods & Lighting"),
        CategoryLevel3("Other Cameras & Studio Gear")
    )

    val gamingLevel3: List<CategoryLevel3> = listOf(
        CategoryLevel3(
            "Gaming Consoles",
            level4 = listOf(
                "PS5 / PlayStation 5",
                "PS4 / PlayStation 4",
                "Xbox Series X|S & Xbox One",
                "Xbox 360 & Classic Xbox",
                "Nintendo Switch",
                "Nintendo Wii & Handhelds",
                "Other Consoles"
            )
        ),
        CategoryLevel3("Video Games"),
        CategoryLevel3("Controllers & Gaming Accessories"),
        CategoryLevel3("Console Parts & Repair Tools"),
        CategoryLevel3("Gaming Merchandise")
    )

    // Leisure / Sports / Hobbies
    val sportsLevel3: List<CategoryLevel3> = listOf(
        CategoryLevel3("Fitness & Gym Equipment"),
        CategoryLevel3(
            "Cycling",
            level4 = listOf("Bicycles", "Electric Bikes (e-Bikes)", "Bicycle Accessories"),
            regionalLabels = mapOf("NL" to "Fietsen / Cycling", "DE" to "Fahrräder & E-Bikes")
        ),
        CategoryLevel3(
            "Camping & Outdoor Gear",
            level4 = listOf("Camping Equipment", "Caravan Accessories", "Hiking Gear", "Tents", "Trailer Tents")
        ),
        CategoryLevel3("Boxing & Martial Arts"),
        CategoryLevel3("Fishing Equipment"),
        CategoryLevel3("Football & Soccer Gear", regionalLabels = mapOf("US" to "Soccer Gear", "CA" to "Soccer Gear")),
        CategoryLevel3("Golf & Team Sports"),
        CategoryLevel3("Inline Skates & Skateboards"),
        CategoryLevel3("Luggage, Suitcases & Travel Bags"),
        CategoryLevel3("Metal Detectors"),
        CategoryLevel3("Scooters & Electric Scooters"),
        CategoryLevel3("Skiing & Snowboarding"),
        CategoryLevel3("Snooker, Pool & Billiards"),
        CategoryLevel3("Squash & Racket Sports"),
        CategoryLevel3("Swimming & Diving Gear"),
        CategoryLevel3("Tennis Racquets & Gear"),
        CategoryLevel3("Watersports Equipment"),
        CategoryLevel3("Winter & Water Sports"),
        CategoryLevel3("Other Sports Equipment")
    )

    val booksMediaLevel3: List<CategoryLevel3> = listOf(
        CategoryLevel3("Audiobooks"),
        CategoryLevel3("Books"),
        CategoryLevel3("Comics & Graphic Novels"),
        CategoryLevel3("Games & Board Games"),
        CategoryLevel3("Magazines"),
        CategoryLevel3("CDs, DVDs & Vinyl Records")
    )

    val musicInstrumentsLevel3: List<CategoryLevel3> = listOf(
        CategoryLevel3("Drums & Percussion"),
        CategoryLevel3("Guitars & Accessories"),
        CategoryLevel3("Keyboards & Pianos"),
        CategoryLevel3("String Instruments"),
        CategoryLevel3("Woodwind Instruments"),
        CategoryLevel3("Studio & Live Music Equipment"),
        CategoryLevel3(
            "DJ & Performance Equipment",
            level4 = listOf("Decks & Turntables", "Mixers", "Other DJ Equipment")
        ),
        CategoryLevel3("Other Musical Instruments")
    )

    // Jobs (under Jobs & Services > Jobs)
    val jobsLevel3: List<CategoryLevel3> = listOf(
        CategoryLevel3("Admin / Data Entry"),
        CategoryLevel3("Accounting & Finance"),
        CategoryLevel3("Advertising & PR"),
        CategoryLevel3("Arts, Entertainment & Publishing"),
        CategoryLevel3("Clerical & Administrative"),
        CategoryLevel3("Customer Service & Retail"),
        CategoryLevel3("Education & Training"),
        CategoryLevel3("Engineering"),
        CategoryLevel3("Architecture & Construction"),
        CategoryLevel3("Food / Restaurants / Cafe (F&B)"),
        CategoryLevel3("Gardening & Landscaping"),
        CategoryLevel3("Healthcare & Medical"),
        CategoryLevel3("Human Resources"),
        CategoryLevel3("IT (Technology)"),
        CategoryLevel3("Internet & Digital"),
        CategoryLevel3("Legal"),
        CategoryLevel3("Manual Labour"),
        CategoryLevel3("Manufacturing & Operations"),
        CategoryLevel3("Marketing"),
        CategoryLevel3("Media & Creative"),
        CategoryLevel3("Non-profit & Volunteer"),
        CategoryLevel3("Real Estate & Property", regionalLabels = mapOf("GB" to "Estate Agents", "IE" to "Estate Agents")),
        CategoryLevel3("Sales & Marketing"),
        CategoryLevel3("Transport & Delivery"),
        CategoryLevel3(
            "Apprenticeships & Internships",
            regionalLabels = mapOf(
                "DE" to "Ausbildung & Praktikum",
                "AT" to "Lehre & Praktikum",
                "CH" to "Lehrstellen & Praktika",
                "GB" to "Apprenticeships",
                "US" to "Internships & Entry-Level"
            )
        ),
        CategoryLevel3("Other Jobs")
    )

    // Deep Services tree (under Jobs & Services > Services) — country-neutral
    val servicesLevel3: List<CategoryLevel3> = listOf(
        CategoryLevel3("Appliance Repair"),
        CategoryLevel3(
            "Automotive & Motoring Services",
            level4 = listOf(
                "Car Breakers & Dismantlers",
                "Car Servicing & Repair",
                "Car Valeting & Detailing",
                "Garage & Mechanic Services",
                "Car Rental Services",
                "Vehicle Inspection & Roadworthiness",
                "Tyre & Wheel Fitting",
                "Vehicle Recovery & Towing",
                "Vehicle Body Repair",
                "Windscreen Repair",
                "Other Motoring Services"
            ),
            level4RegionalLabels = mapOf(
                "Vehicle Inspection & Roadworthiness" to mapOf(
                    "GB" to "MOT Testing",
                    "DE" to "TÜV / HU Inspection",
                    "AT" to "Pickerl / §57a Inspection",
                    "IE" to "NCT Testing",
                    "FR" to "Contrôle Technique",
                    "AU" to "Roadworthy / Pink Slip",
                    "US" to "Safety & Emissions Inspection"
                )
            )
        ),
        CategoryLevel3(
            "Business & Office Services",
            level4 = listOf(
                "Accountants & Accountancy",
                "Design, Printing & Promotion",
                "General Office Services",
                "Insurance Services & Brokers",
                "Management Consulting",
                "Marketing & PR Services",
                "Mortgage Brokers",
                "Secretarial Services",
                "Security Services",
                "Legal Services & Attorneys",
                "Writing, Editing & Copywriting",
                "Other Business Services"
            ),
            level4RegionalLabels = mapOf(
                "Legal Services & Attorneys" to mapOf(
                    "GB" to "Solicitors & Legal Services",
                    "IE" to "Solicitors & Legal Services",
                    "US" to "Attorneys & Legal Services"
                )
            )
        ),
        CategoryLevel3("Cleaning & Disinfection"),
        CategoryLevel3(
            "Computers & Telecoms Services",
            level4 = listOf(
                "Computer Repair",
                "Phone & Tablet Repair",
                "Software Development & Support",
                "Telecoms, ISP & ICT Services"
            )
        ),
        CategoryLevel3("Film, Photo, Video & Media"),
        CategoryLevel3("Florists"),
        CategoryLevel3(
            "Food & Drink Services",
            level4 = listOf(
                "Bars & Pubs",
                "Catering Services",
                "Food Stores & Grocers",
                "Restaurants",
                "Takeaway & Fast Food",
                "Other Food & Drink"
            )
        ),
        CategoryLevel3(
            "Health, Beauty & Fitness",
            level4 = listOf(
                "Acupuncture & Homeopathy",
                "Alternative Therapy",
                "Beauty Treatments",
                "Chiropodists & Podiatrists",
                "Chiropractors",
                "Clinics & Wellness Retreats",
                "Counselling & Coaching",
                "Dental Care",
                "Hairdressing & Barbers",
                "Hypnotherapy",
                "Deep Tissue Massage",
                "Sports Massage",
                "Swedish Massage",
                "Thai Massage",
                "Other Massage Therapies",
                "Medical & Mental Health",
                "Nutrition Services",
                "Personal Trainers",
                "Physiotherapy & Rehab",
                "Tattoo & Piercing Studios",
                "Vision, Opticians & Eye Care",
                "Other Health & Beauty"
            )
        ),
        CategoryLevel3(
            "Lessons, Training & Tutoring",
            level4 = listOf(
                "Academic Tuition & Tutors",
                "Arts & Crafts Classes",
                "Business Tuition & Classes",
                "Computer & IT Lessons",
                "Dance Lessons & Classes",
                "Driving Lessons & Instructors",
                "Language Lessons & Tutors",
                "Music Lessons & Tutors",
                "Sport, Health & Fitness Coaching",
                "Other Tuition & Training"
            )
        ),
        CategoryLevel3("Marine Services"),
        CategoryLevel3(
            "Social Care & Mobility",
            level4 = listOf("Childcare", "Disability Care", "Nursing & Home Care", "Social Care Providers")
        ),
        CategoryLevel3(
            "Trades & Construction Services",
            level4 = listOf(
                "Architects", "Bathroom Fitters", "Bedroom Fitters", "Builders & General Construction",
                "Carpenters & Joinery", "Chimney Sweeps", "Damp Proofing", "Demolition Services",
                "Electricians", "Engineering Services", "Fencing Contractors", "Flooring Contractors",
                "Furniture Assembly", "Gardeners & Landscaping", "Garages, Sheds & Outbuildings",
                "General Handyman", "Glaziers & Glass Repair", "Groundworks", "Heavy Equipment Services",
                "Home Insulation", "Locksmith & Home Security", "Installation & Repair",
                "Interior Design", "Kitchen Fitters", "Loft Conversions", "Painting & Decorating",
                "Paving & Driveways", "Pest & Vermin Control", "Plastering Services",
                "Plumbing, Gas & Heating", "Property Maintenance", "Property Reports & Inspections",
                "Restoration Services", "Roofing Services", "Scaffolding", "Shop & Commercial Fitters",
                "Sign Makers", "Dumpster / Skip Hire & Waste Removal", "Solar Panels", "Surveyors",
                "Tiling Services", "Tree Surgeons & Arborists", "TV Aerial & Satellite",
                "Windows & Doors Fitters"
            ),
            level4RegionalLabels = mapOf(
                "Dumpster / Skip Hire & Waste Removal" to mapOf(
                    "GB" to "Skip Hire & Waste Disposal",
                    "IE" to "Skip Hire & Waste Disposal",
                    "AU" to "Skip Bin Hire & Waste"
                )
            )
        ),
        CategoryLevel3("Renovation & Designs"),
        CategoryLevel3("Electrical & Plumbing / Repair"),
        CategoryLevel3(
            "Air Conditioning",
            regionalLabels = mapOf(
                "DE" to "Heizung, Klima & Wärmepumpe",
                "AT" to "Heizung & Klima",
                "CH" to "Heizung & Klima",
                "GB" to "Boiler, Heating & Cooling",
                "IE" to "Boiler & Heating Services",
                "US" to "HVAC Heating & Cooling",
                "CA" to "HVAC & Furnace Services",
                "SE" to "Värmepump & Ventilation",
                "NO" to "Varmepumpe & Ventilasjon",
                "FI" to "Lämpöpumput & Ilmastointi"
            )
        ),
        CategoryLevel3(
            "Transport, Moving & Storage",
            level4 = listOf(
                "Bus & Coach Hire", "Car Hire", "Courier & Parcel Delivery",
                "Limousine & Chauffeur Hire", "Storage Services", "Taxi & Private Hire",
                "Removals & Moving", "Van & Truck Hire", "Other Vehicle Hire"
            )
        ),
        CategoryLevel3("Moving & Delivery"),
        CategoryLevel3(
            "Website & Digital Services",
            level4 = listOf("Website Design", "Web Development", "Website Hosting & Support")
        ),
        CategoryLevel3(
            "Wedding & Event Services",
            level4 = listOf(
                "Disco & DJ Hire", "Event Organisers & Planners", "Marquee & Tent Hire",
                "Photography, Video & Film", "Wedding & Reception Venues", "Other Wedding Services"
            )
        ),
        CategoryLevel3("Tuition / Education"),
        CategoryLevel3("Events & Others"),
        CategoryLevel3("Other Services")
    )

    // Community Level 2s
    val communityLevel2: List<CategoryLevel2> = listOf(
        CategoryLevel2("Announcements"),
        CategoryLevel2(
            name = "Yard, Garage & Flea Markets",
            regionalLabels = mapOf(
                "GB" to "Car Boot, Garage & Jumble Sales",
                "IE" to "Car Boot & Market Sales",
                "AU" to "Garage Sales & Markets",
                "DE" to "Flohmarkt & Hofflohmarkt"
            )
        ),
        CategoryLevel2("Carpool & Rideshare"),
        CategoryLevel2(
            name = "Classes & Workshops",
            level3 = listOf(
                CategoryLevel3("Computer & Multimedia Classes"),
                CategoryLevel3("Fitness Classes"),
                CategoryLevel3("Language Classes"),
                CategoryLevel3("Music, Theatre & Dance"),
                CategoryLevel3("Self-Defense & Martial Arts"),
                CategoryLevel3("Tutoring & Private Lessons"),
                CategoryLevel3("Other Classes")
            )
        ),
        CategoryLevel2("Community Activities"),
        CategoryLevel2("Events"),
        CategoryLevel2("Genealogy & Ancestry"),
        CategoryLevel2("Lost and Found"),
        CategoryLevel2("Musicians, Artists & Bands"),
        CategoryLevel2("Sports Teams & Teammates"),
        CategoryLevel2("Spiritual Services"),
        CategoryLevel2("Travel Partners"),
        CategoryLevel2("Volunteers")
    )

    // Boats Level 2s
    val boatsLevel2: List<CategoryLevel2> = listOf(
        CategoryLevel2("Power Boats & Motor Boats"),
        CategoryLevel2("Sail Boats"),
        CategoryLevel2("Canal & Narrow Boats"),
        CategoryLevel2("House Boats"),
        CategoryLevel2("Dinghies & Inflatables"),
        CategoryLevel2("Work & Fishing Boats"),
        CategoryLevel2("Jet Skis & Personal Watercraft"),
        CategoryLevel2("Canoes & Kayaks"),
        CategoryLevel2("Boat Trailers"),
        CategoryLevel2("Marine Engines"),
        CategoryLevel2("Boat Accessories"),
        CategoryLevel2("Boat Chartering", legacyCategoryOverride = ListingCategory.SERVICES)
    )

    // Search synonyms so global names still match familiar regional & shorthand queries
    val searchAliases: Map<String, List<String>> = mapOf(
        "Vehicle Inspection & Roadworthiness" to listOf("mot", "tuv", "hu", "nct", "controle technique", "rwc", "roadworthy", "emissions"),
        "Legal Services & Attorneys" to listOf("solicitor", "lawyer", "barrister", "attorney", "notary"),
        "Dumpster / Skip Hire & Waste Removal" to listOf("skip hire", "skip bin", "rubbish removal", "junk removal", "dumpster"),
        "Yard, Garage & Flea Markets" to listOf("car boot", "jumble sale", "yard sale", "garage sale", "flea market", "rummage"),
        "Real Estate & Property" to listOf("estate agent", "realtor", "property manager", "letting agent"),
        "Real Estate Agents" to listOf("estate agent", "realtor", "letting agent", "broker"),
        "Domestic Holiday Accommodation" to listOf("uk holiday", "staycation", "local cottage", "holiday let"),
        "Strollers & Car Seats" to listOf("pram", "buggy", "pushchair", "travel system"),
        "Vacuum Cleaners" to listOf("hoover", "dyson", "cordless vac"),
        "Phones" to listOf("mobile", "cell phone", "smartphone", "iphone", "android", "pixel", "samsung"),
        "Headphones, Earbuds & AirPods" to listOf("earphones", "headset", "airpods", "earbuds"),
        "Gaming Consoles" to listOf("ps5", "ps4", "playstation", "xbox", "nintendo", "switch", "wii"),
        "Apartments" to listOf("flat", "condo", "maisonette", "unit", "loft"),
        "Houses" to listOf("home", "villa", "cottage", "bungalow", "detached", "semi-detached", "terraced"),
        "Puppies & Dogs" to listOf("puppy", "puppies", "dog", "dogs", "doggo"),
        "Kittens & Cats" to listOf("kitten", "kittens", "cat", "cats"),
        "Trades & Construction Services" to listOf("tradesman", "tradesmen", "contractor", "builder", "plumber", "electrician", "roofer", "handyman"),
        "Carpool & Rideshare" to listOf("lift share", "rideshare", "car share", "commute"),
        "Boat Chartering" to listOf("yacht charter", "boat rental", "sailing trip"),
        "Power Boats & Motor Boats" to listOf("speedboat", "motorboat", "yacht"),
        "Refrigerators & Washing Machines" to listOf("fridge", "freezer", "washer", "appliance"),
        "Lost and Found" to listOf("missing", "found item", "lost wallet", "lost keys"),
        "Missing, Lost & Found Pets" to listOf("lost dog", "lost cat", "missing pet", "found pet")
    )
}
