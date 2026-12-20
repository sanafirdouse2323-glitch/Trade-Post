package com.example.model

import java.text.NumberFormat
import java.util.Currency
import java.util.Locale

data class CityRegion(
    val name: String,
    val localities: List<String>,
    val latitude: Double,
    val longitude: Double
)

data class StateRegion(
    val name: String,
    val cities: List<CityRegion>
)

data class CountryRegion(
    val code: String,
    val name: String,
    val flagEmoji: String,
    val currencyCode: String,
    val currencySymbol: String,
    val usesKilometers: Boolean,
    val isEuOrNordic: Boolean,
    val states: List<StateRegion>
) {
    val defaultCity: String
        get() = states.firstOrNull()?.cities?.firstOrNull()?.name.orEmpty()
}

object MarketplaceRegions {

    val countries: List<CountryRegion> = listOf(
        // GERMANY — All 16 Federal States (Bundesländer), cities, towns & villages
        CountryRegion(
            code = "DE",
            name = "Germany",
            flagEmoji = "🇩🇪",
            currencyCode = "EUR",
            currencySymbol = "€",
            usesKilometers = true,
            isEuOrNordic = true,
            states = listOf(
                StateRegion(
                    name = "Berlin",
                    cities = listOf(
                        CityRegion("Berlin", listOf("Mitte", "Kreuzberg", "Prenzlauer Berg", "Friedrichshain", "Charlottenburg", "Neukölln", "Steglitz", "Wannsee", "Köpenick", "Lübars (Village)"), 52.5200, 13.4050)
                    )
                ),
                StateRegion(
                    name = "Bavaria",
                    cities = listOf(
                        CityRegion("Munich", listOf("Schwabing", "Altstadt-Lehel", "Maxvorstadt", "Glockenbachviertel", "Bogenhausen", "Sendling", "Pasing"), 48.1351, 11.5820),
                        CityRegion("Nuremberg", listOf("Altstadt", "Gostenhof", "St. Johannis", "Erlenstegen", "Langwasser"), 49.4521, 11.0767),
                        CityRegion("Augsburg", listOf("Innenstadt", "Jakobervorstadt", "Lechhausen", "Göggingen"), 48.3705, 10.8978),
                        CityRegion("Regensburg", listOf("Altstadt", "Stadtamhof", "Kumpfmühl"), 49.0134, 12.1016),
                        CityRegion("Garmisch-Partenkirchen", listOf("Garmisch", "Partenkirchen", "Mittenwald (Village)", "Grainau (Village)", "Oberammergau (Village)"), 47.4917, 11.0955),
                        CityRegion("Berchtesgaden", listOf("Markt Berchtesgaden", "Ramsau (Village)", "Schönau am Königssee (Village)"), 47.6305, 13.0017)
                    )
                ),
                StateRegion(
                    name = "Baden-Württemberg",
                    cities = listOf(
                        CityRegion("Stuttgart", listOf("Stuttgart-Mitte", "Stuttgart-West", "Bad Cannstatt", "Vaihingen", "Degerloch"), 48.7758, 9.1829),
                        CityRegion("Heidelberg", listOf("Altstadt", "Neuenheim", "Handschuhsheim", "Ziegelhausen"), 49.3988, 8.6724),
                        CityRegion("Freiburg im Breisgau", listOf("Altstadt", "Wiehre", "Herdern", "Vauban", "Kirchzarten (Village)"), 47.9990, 7.8421),
                        CityRegion("Karlsruhe", listOf("Innenstadt", "Südstadt", "Durlach", "Ettlingen"), 49.0069, 8.4037),
                        CityRegion("Black Forest Towns & Villages", listOf("Triberg", "Titisee-Neustadt", "Baiersbronn (Village)", "Sasbachwalden (Village)", "Gengenbach"), 48.1310, 8.2320)
                    )
                ),
                StateRegion(
                    name = "Hamburg",
                    cities = listOf(
                        CityRegion("Hamburg", listOf("Eimsbüttel", "Altona", "St. Pauli", "Eppendorf", "Winterhude", "HafenCity", "Blankenese", "Vierlande (Villages)"), 53.5511, 9.9937)
                    )
                ),
                StateRegion(
                    name = "North Rhine-Westphalia",
                    cities = listOf(
                        CityRegion("Cologne", listOf("Ehrenfeld", "Belgisches Viertel", "Altstadt-Süd", "Nippes", "Lindenthal", "Rodenkirchen"), 50.9375, 6.9603),
                        CityRegion("Düsseldorf", listOf("Bilk", "Altstadt", "Pempelfort", "Flingern", "Kaiserswerth"), 51.2277, 6.7735),
                        CityRegion("Dortmund", listOf("Kreuzviertel", "Innenstadt", "Hörde", "Aplerbeck"), 51.5136, 7.4653),
                        CityRegion("Essen", listOf("Rüttenscheid", "Kettwig", "Werden", "Steele"), 51.4556, 7.0116),
                        CityRegion("Münster", listOf("Altstadt", "Kreuzviertel", "Gievenbeck", "Wolbeck (Village)"), 51.9607, 7.6261),
                        CityRegion("Eifel & Sauerland Villages", listOf("Monschau (Village)", "Winterberg", "Schmallenberg (Village)"), 50.5539, 6.2421)
                    )
                ),
                StateRegion(
                    name = "Hesse",
                    cities = listOf(
                        CityRegion("Frankfurt", listOf("Sachsenhausen", "Nordend", "Bornheim", "Westend", "Bockenheim", "Höchst"), 50.1109, 8.6821),
                        CityRegion("Wiesbaden", listOf("Mitte", "Biebrich", "Sonnenberg", "Eltville am Rhein (Village)"), 50.0782, 8.2398),
                        CityRegion("Kassel", listOf("Vorderer Westen", "Bad Wilhelmshöhe", "Mitte"), 51.3127, 9.4797),
                        CityRegion("Darmstadt", listOf("Martinsviertel", "Bessungen", "Eberstadt"), 49.8728, 8.6512)
                    )
                ),
                StateRegion(
                    name = "Lower Saxony",
                    cities = listOf(
                        CityRegion("Hanover", listOf("Linden", "List", "Nordstadt", "Südstadt", "Herrenhausen"), 52.3759, 9.7320),
                        CityRegion("Göttingen", listOf("Innenstadt", "Ostviertel", "Weende", "Geismar"), 51.5413, 9.9158),
                        CityRegion("Lüneburg & Heath Villages", listOf("Altstadt Lüneburg", "Undeloh (Village)", "Wilsede (Village)", "Celle"), 53.2464, 10.4115)
                    )
                ),
                StateRegion(
                    name = "Saxony",
                    cities = listOf(
                        CityRegion("Dresden", listOf("Neustadt", "Altstadt", "Blasewitz", "Striesen", "Loschwitz"), 51.0504, 13.7373),
                        CityRegion("Leipzig", listOf("Plagwitz", "Connewitz", "Gohlis", "Zentrum", "Südvorstadt"), 51.3397, 12.3731),
                        CityRegion("Saxon Switzerland Villages", listOf("Rathen (Village)", "Bad Schandau", "Meißen"), 50.9585, 14.0802)
                    )
                ),
                StateRegion(
                    name = "Rhineland-Palatinate",
                    cities = listOf(
                        CityRegion("Mainz", listOf("Altstadt", "Neustadt", "Gonsenheim", "Bretzenheim"), 49.9929, 8.2473),
                        CityRegion("Koblenz & Moselle Villages", listOf("Altstadt Koblenz", "Cochem", "Beilstein (Village)", "Bernkastel-Kues"), 50.3569, 7.5890)
                    )
                ),
                StateRegion(
                    name = "Schleswig-Holstein",
                    cities = listOf(
                        CityRegion("Kiel", listOf("Ravensberg", "Blücherplatz", "Holtenau", "Schilksee"), 54.3233, 10.1228),
                        CityRegion("Lübeck & Coastal Villages", listOf("Altstadt Lübeck", "Travemünde", "Timmendorfer Strand", "Sankt Peter-Ording (Village)"), 53.8655, 10.6866)
                    )
                ),
                StateRegion(
                    name = "Brandenburg",
                    cities = listOf(
                        CityRegion("Potsdam", listOf("Innenstadt", "Babelsberg", "Bornstedt", "Werder (Havel)"), 52.3906, 13.0645),
                        CityRegion("Spreewald Villages", listOf("Lübbenau", "Lehde (Village)", "Burg (Spreewald)"), 51.8673, 13.9631)
                    )
                ),
                StateRegion(
                    name = "Saxony-Anhalt",
                    cities = listOf(
                        CityRegion("Magdeburg", listOf("Altstadt", "Stadtfeld Ost", "Buckau"), 52.1205, 11.6276),
                        CityRegion("Harz Towns & Villages", listOf("Wernigerode", "Quedlinburg", "Schierke (Village)"), 51.8350, 10.7853)
                    )
                ),
                StateRegion(
                    name = "Thuringia",
                    cities = listOf(
                        CityRegion("Erfurt", listOf("Altstadt", "Andreasvorstadt", "Brühlervorstadt"), 50.9848, 11.0299),
                        CityRegion("Weimar & Thuringian Villages", listOf("Weimar Zentrum", "Oberhof (Village)", "Eisenach"), 50.9795, 11.3235)
                    )
                ),
                StateRegion(
                    name = "Mecklenburg-Vorpommern",
                    cities = listOf(
                        CityRegion("Rostock", listOf("Kröpeliner-Tor-Vorstadt", "Stadtmitte", "Warnemünde"), 54.0924, 12.0991),
                        CityRegion("Rügen & Baltic Villages", listOf("Binz", "Sellin (Village)", "Ahrenshoop (Village)", "Schwerin"), 54.4009, 13.6091)
                    )
                ),
                StateRegion(
                    name = "Saarland",
                    cities = listOf(
                        CityRegion("Saarbrücken", listOf("St. Johann", "Nauwieser Viertel", "Alt-Saarbrücken", "Mettlach (Village)"), 49.2402, 6.9969)
                    )
                ),
                StateRegion(
                    name = "Bremen",
                    cities = listOf(
                        CityRegion("Bremen", listOf("Viertel", "Schnoor", "Schwachhausen", "Findorff", "Bremerhaven"), 53.0793, 8.8017)
                    )
                )
            )
        ),

        // UNITED KINGDOM — England, Scotland, Wales & Northern Ireland with cities, towns & villages
        CountryRegion(
            code = "GB",
            name = "United Kingdom",
            flagEmoji = "🇬🇧",
            currencyCode = "GBP",
            currencySymbol = "£",
            usesKilometers = false,
            isEuOrNordic = false,
            states = listOf(
                StateRegion(
                    name = "England",
                    cities = listOf(
                        CityRegion("London", listOf("Shoreditch", "Camden", "Soho", "Canary Wharf", "Greenwich", "Kensington", "Brixton", "Hampstead", "Richmond"), 51.5072, -0.1276),
                        CityRegion("Manchester", listOf("Northern Quarter", "Didsbury", "Ancoats", "Deansgate", "Chorlton", "Altrincham"), 53.4808, -2.2426),
                        CityRegion("Birmingham", listOf("Jewellery Quarter", "Moseley", "Digbeth", "Edgbaston", "Harborne"), 52.4862, -1.8904),
                        CityRegion("Bristol", listOf("Clifton", "Harbourside", "Stokes Croft", "Redland", "Southville"), 51.4545, -2.5879),
                        CityRegion("Leeds", listOf("Headingley", "Chapel Allerton", "City Centre", "Horsforth"), 53.8008, -1.5491),
                        CityRegion("Liverpool", listOf("Baltic Triangle", "Lark Lane", "Albert Dock", "Woolton (Village)"), 53.4084, -2.9916),
                        CityRegion("Oxford", listOf("Jericho", "Summertown", "Headington", "Cowley", "Burford (Village)"), 51.7520, -1.2577),
                        CityRegion("Cambridge", listOf("City Centre", "Chesterton", "Mill Road", "Grantchester (Village)"), 52.2053, 0.1218),
                        CityRegion("Brighton", listOf("North Laine", "Hove", "Kemptown", "Rottingdean (Village)"), 50.8225, -0.1372),
                        CityRegion("Bath & Cotswolds Villages", listOf("Bath City Centre", "Bourton-on-the-Water (Village)", "Bibury (Village)", "Castle Combe (Village)", "Stow-on-the-Wold"), 51.3758, -2.3599),
                        CityRegion("Lake District & Yorkshire Villages", listOf("Windermere", "Ambleside", "Grasmere (Village)", "Haworth (Village)", "Robin Hood's Bay (Village)"), 54.3795, -2.9065)
                    )
                ),
                StateRegion(
                    name = "Scotland",
                    cities = listOf(
                        CityRegion("Edinburgh", listOf("Stockbridge", "Old Town", "Leith", "Morningside", "New Town", "Cramond (Village)"), 55.9533, -3.1883),
                        CityRegion("Glasgow", listOf("Finnieston", "West End", "Merchant City", "Shawlands", "Luss (Village)"), 55.8642, -4.2518),
                        CityRegion("Aberdeen", listOf("Old Aberdeen", "West End", "Rosemount", "Ballater (Village)"), 57.1497, -2.0943),
                        CityRegion("Inverness & Highlands", listOf("Inverness Centre", "Fort William", "Glencoe (Village)", "Portree (Skye)", "Dornoch (Village)"), 57.4778, -4.2247),
                        CityRegion("St Andrews & Fife", listOf("St Andrews", "Crail (Village)", "Anstruther (Village)", "Falkland (Village)"), 56.3398, -2.7967)
                    )
                ),
                StateRegion(
                    name = "Wales",
                    cities = listOf(
                        CityRegion("Cardiff", listOf("Pontcanna", "Cardiff Bay", "Roath", "City Centre", "Llandaff"), 51.4816, -3.1791),
                        CityRegion("Swansea", listOf("Uplands", "Mumbles (Village)", "Maritime Quarter", "Rhossili (Village)"), 51.6214, -3.9436),
                        CityRegion("Snowdonia & North Wales", listOf("Bangor", "Conwy", "Betws-y-Coed (Village)", "Beddgelert (Village)", "Portmeirion (Village)"), 53.0928, -3.8003)
                    )
                ),
                StateRegion(
                    name = "Northern Ireland",
                    cities = listOf(
                        CityRegion("Belfast", listOf("Cathedral Quarter", "Botanic", "Titanic Quarter", "Lisburn Road", "Holywood"), 54.5973, -5.9301),
                        CityRegion("Derry / Londonderry", listOf("Walled City", "Waterside", "Culmore"), 54.9966, -7.3086),
                        CityRegion("Causeway Coast Villages", listOf("Portrush", "Bushmills (Village)", "Cushendall (Village)", "Ballycastle"), 55.2044, -6.5179)
                    )
                )
            )
        ),

        // MALAYSIA — All 13 States + 3 Federal Territories, cities, towns & kampung/villages
        CountryRegion(
            code = "MY",
            name = "Malaysia",
            flagEmoji = "🇲🇾",
            currencyCode = "MYR",
            currencySymbol = "RM",
            usesKilometers = true,
            isEuOrNordic = false,
            states = listOf(
                StateRegion(
                    name = "Kuala Lumpur",
                    cities = listOf(
                        CityRegion("Kuala Lumpur", listOf("Bangsar", "Mont Kiara", "KLCC", "Bukit Bintang", "Cheras", "Desa ParkCity", "Wangsa Maju", "TTDI", "Kampung Baru (Village)", "Kepong"), 3.1390, 101.6869)
                    )
                ),
                StateRegion(
                    name = "Selangor",
                    cities = listOf(
                        CityRegion("Petaling Jaya", listOf("SS2", "Damansara Uptown", "Bandar Utama", "Ara Damansara", "Kelana Jaya", "Kota Damansara"), 3.1073, 101.6067),
                        CityRegion("Subang Jaya", listOf("SS15", "USJ", "Sunway", "Putra Heights", "Subang Hi-Tech"), 3.0567, 101.5851),
                        CityRegion("Shah Alam", listOf("Setia Alam", "Seksyen 7", "Kota Kemuning", "Glenmarie", "Bukit Jelutong"), 3.0738, 101.5183),
                        CityRegion("Klang", listOf("Bandar Bukit Tinggi", "Bandar Botanic", "Port Klang", "Pulau Ketam (Village)"), 3.0449, 101.4456),
                        CityRegion("Kajang & Bangi", listOf("Sungai Chua", "Bandar Baru Bangi", "Semenyih", "Hulu Langat (Village)"), 2.9935, 101.7874),
                        CityRegion("Kuala Selangor & Sekinchan", listOf("Sekinchan (Village)", "Sungai Besar (Village)", "Tanjong Karang (Village)", "Kampung Kuantan (Village)"), 3.5494, 101.1003)
                    )
                ),
                StateRegion(
                    name = "Putrajaya",
                    cities = listOf(
                        CityRegion("Putrajaya", listOf("Precinct 1", "Precinct 8", "Precinct 9", "Precinct 11", "Precinct 16", "Cyberjaya Edge"), 2.9264, 101.6964)
                    )
                ),
                StateRegion(
                    name = "Penang",
                    cities = listOf(
                        CityRegion("George Town", listOf("Tanjung Bungah", "Pulau Tikus", "Gurney", "Jelutong", "Bayan Lepas", "Batu Ferringhi"), 5.4141, 100.3288),
                        CityRegion("Butterworth & Seberang Perai", listOf("Raja Uda", "Perai", "Bukit Mertajam", "Nibong Tebal"), 5.3991, 100.3638),
                        CityRegion("Balik Pulau Villages", listOf("Balik Pulau Town", "Kampung Sungai Pinang (Village)", "Teluk Bahang (Village)", "Pantai Acheh (Village)"), 5.3519, 100.2367)
                    )
                ),
                StateRegion(
                    name = "Johor",
                    cities = listOf(
                        CityRegion("Johor Bahru", listOf("Mount Austin", "Iskandar Puteri", "Taman Pelangi", "Skudai", "Permas Jaya"), 1.4927, 103.7414),
                        CityRegion("Batu Pahat", listOf("Town Centre", "Taman Bukit Pasir", "Parit Raja", "Yong Peng"), 1.8548, 102.9325),
                        CityRegion("Muar & Kluang", listOf("Muar Bandar Maharani", "Kluang Town", "Tangkak", "Kampung Kukup (Village)"), 2.0442, 102.5689),
                        CityRegion("Mersing & Desaru", listOf("Mersing", "Desaru Coast", "Kota Tinggi", "Kampung Air Batang (Village)"), 2.4309, 103.8361)
                    )
                ),
                StateRegion(
                    name = "Perak",
                    cities = listOf(
                        CityRegion("Ipoh", listOf("Ipoh Garden", "Greentown", "Old Town", "Tambun", "Menglembu"), 4.5975, 101.0901),
                        CityRegion("Taiping & Kuala Kangsar", listOf("Taiping Lake Gardens", "Kamunting", "Kuala Sepetang (Village)", "Kuala Kangsar"), 4.8519, 100.7416),
                        CityRegion("Teluk Intan & Pangkor", listOf("Teluk Intan", "Lumut", "Sitiawan", "Kampung Sungai Pinang Pangkor (Village)"), 4.0224, 101.0213)
                    )
                ),
                StateRegion(
                    name = "Pahang",
                    cities = listOf(
                        CityRegion("Kuantan", listOf("Teluk Cempedak", "Indera Mahkota", "Beserah (Village)", "Cherating (Village)"), 3.8077, 103.3260),
                        CityRegion("Cameron Highlands", listOf("Tanah Rata", "Brinchang", "Ringlet", "Kampung Raja (Village)"), 4.4718, 101.3765),
                        CityRegion("Bentong & Temerloh", listOf("Bentong", "Genting Highlands", "Janda Baik (Village)", "Temerloh"), 3.5223, 101.9087)
                    )
                ),
                StateRegion(
                    name = "Kedah",
                    cities = listOf(
                        CityRegion("Alor Setar", listOf("Mergong", "Alor Mengkudu", "Anak Bukit", "Kuala Kedah (Village)"), 6.1248, 100.3678),
                        CityRegion("Langkawi", listOf("Kuah", "Pantai Cenang", "Padang Matsirat (Village)", "Kampung Ulu Melaka (Village)"), 6.3500, 99.8000),
                        CityRegion("Sungai Petani", listOf("Bandar Amanjaya", "Taman Sejati", "Merbok (Village)"), 5.6470, 100.4877)
                    )
                ),
                StateRegion(
                    name = "Kelantan",
                    cities = listOf(
                        CityRegion("Kota Bharu", listOf("Kubang Kerian", "Wakaf Che Yeh", "Pengkalan Chepa", "Pantai Cahaya Bulan (Village)"), 6.1254, 102.2381),
                        CityRegion("Bachok & Pasir Mas", listOf("Bachok", "Pasir Mas", "Tumpat", "Kampung Laut (Village)"), 6.0470, 102.3932)
                    )
                ),
                StateRegion(
                    name = "Terengganu",
                    cities = listOf(
                        CityRegion("Kuala Terengganu", listOf("Batu Buruk", "Gong Badak", "Losong (Village)", "Kampung Cina"), 5.3117, 103.1324),
                        CityRegion("Kemaman & Besut", listOf("Chukai (Kemaman)", "Dungun", "Kuala Besut (Village)", "Marang (Village)"), 4.2332, 103.4211)
                    )
                ),
                StateRegion(
                    name = "Negeri Sembilan",
                    cities = listOf(
                        CityRegion("Seremban", listOf("Seremban 2", "Senawang", "Nilai", "Sendayan", "Kuala Pilah (Village)"), 2.7258, 101.9424),
                        CityRegion("Port Dickson", listOf("Teluk Kemang", "Lukut", "Pasir Panjang (Village)"), 2.5225, 101.7963)
                    )
                ),
                StateRegion(
                    name = "Melaka",
                    cities = listOf(
                        CityRegion("Malacca City", listOf("Jonker Walk", "Ayer Keroh", "Klebang", "Kota Laksamana", "Kampung Morten (Village)"), 2.1896, 102.2501),
                        CityRegion("Alor Gajah & Jasin", listOf("Alor Gajah", "Masjid Tanah", "Jasin", "Merlimau (Village)"), 2.3804, 102.2089)
                    )
                ),
                StateRegion(
                    name = "Perlis",
                    cities = listOf(
                        CityRegion("Kangar", listOf("Kangar Town", "Arau", "Kuala Perlis (Village)", "Padang Besar", "Wang Kelian (Village)"), 6.4414, 100.1986)
                    )
                ),
                StateRegion(
                    name = "Sabah",
                    cities = listOf(
                        CityRegion("Kota Kinabalu", listOf("Luyang", "Likas", "Damai", "KK City Centre", "Penampang", "Inanam"), 5.9804, 116.0735),
                        CityRegion("Sandakan & Tawau", listOf("Sandakan", "Sepilok (Village)", "Tawau", "Semporna", "Lahad Datu"), 5.8402, 118.1179),
                        CityRegion("Kundasang & Ranau Villages", listOf("Kundasang (Village)", "Ranau", "Tambunan (Village)", "Kudat"), 5.9845, 116.5767)
                    )
                ),
                StateRegion(
                    name = "Sarawak",
                    cities = listOf(
                        CityRegion("Kuching", listOf("Tabuan Jaya", "Padungan", "Pending", "Petra Jaya", "Santubong (Village)", "Bako (Village)"), 1.5533, 110.3592),
                        CityRegion("Miri", listOf("Miri City", "Lutong", "Senadin", "Bario Highlands (Village)"), 4.3995, 113.9914),
                        CityRegion("Sibu & Bintulu", listOf("Sibu Town", "Bintulu", "Mukah (Village)", "Kapit"), 2.2873, 111.8305)
                    )
                ),
                StateRegion(
                    name = "Labuan",
                    cities = listOf(
                        CityRegion("Victoria (Labuan)", listOf("Labuan Town", "Pohon Batu", "Kampung Bebuloh (Village)", "Layang-Layangan (Village)"), 5.2831, 115.2308)
                    )
                )
            )
        ),

        // SWEDEN — Counties (Län), cities, towns & villages (Byar)
        CountryRegion(
            code = "SE",
            name = "Sweden",
            flagEmoji = "🇸🇪",
            currencyCode = "SEK",
            currencySymbol = "kr",
            usesKilometers = true,
            isEuOrNordic = true,
            states = listOf(
                StateRegion(
                    name = "Stockholm County",
                    cities = listOf(
                        CityRegion("Stockholm", listOf("Södermalm", "Östermalm", "Vasastan", "Kungsholmen", "Gamla Stan", "Hammarby Sjöstad", "Bromma"), 59.3293, 18.0686),
                        CityRegion("Södertälje & Archipelago Villages", listOf("Södertälje", "Vaxholm", "Sandhamn (Village)", "Sigtuna (Town)", "Norrtälje"), 59.4032, 18.3522)
                    )
                ),
                StateRegion(
                    name = "Västra Götaland",
                    cities = listOf(
                        CityRegion("Gothenburg", listOf("Haga", "Majorna", "Linnéstaden", "Vasastaden", "Lindholmen", "Mölndal"), 57.7089, 11.9746),
                        CityRegion("Borås & Bohuslän Villages", listOf("Borås", "Trollhättan", "Smögen (Village)", "Fjällbacka (Village)", "Marstrand"), 58.3551, 11.2179)
                    )
                ),
                StateRegion(
                    name = "Skåne",
                    cities = listOf(
                        CityRegion("Malmö", listOf("Västra Hamnen", "Möllevången", "Gamla Staden", "Limhamn"), 55.6050, 13.0038),
                        CityRegion("Lund & Helsingborg", listOf("Lund Centrum", "Helsingborg", "Ystad", "Simrishamn", "Kivik (Village)"), 55.7047, 13.1910)
                    )
                ),
                StateRegion(
                    name = "Uppsala",
                    cities = listOf(
                        CityRegion("Uppsala", listOf("Centrum", "Luthagen", "Fålhagen", "Kåbo", "Gamla Uppsala (Village)"), 59.8586, 17.6389)
                    )
                ),
                StateRegion(
                    name = "Östergötland",
                    cities = listOf(
                        CityRegion("Linköping & Norrköping", listOf("Linköping Innerstaden", "Norrköping Industrilandskapet", "Vadstena (Town)", "Söderköping"), 58.4108, 15.6214)
                    )
                ),
                StateRegion(
                    name = "Dalarna",
                    cities = listOf(
                        CityRegion("Falun & Siljan Villages", listOf("Falun", "Borlänge", "Mora", "Leksand (Village)", "Rättvik (Village)", "Tällberg (Village)"), 60.6065, 15.6355)
                    )
                ),
                StateRegion(
                    name = "Jämtland",
                    cities = listOf(
                        CityRegion("Östersund & Åre Villages", listOf("Östersund", "Åre (Village)", "Duved (Village)", "Funäsdalen (Village)"), 63.1767, 14.6361)
                    )
                ),
                StateRegion(
                    name = "Norrbotten",
                    cities = listOf(
                        CityRegion("Luleå & Lapland Villages", listOf("Luleå", "Kiruna", "Abisko (Village)", "Jokkmokk (Village)", "Jukkasjärvi (Village)"), 65.5848, 22.1567)
                    )
                ),
                StateRegion(
                    name = "Västerbotten",
                    cities = listOf(
                        CityRegion("Umeå", listOf("Centrum", "Ålidhem", "Teg", "Skellefteå", "Lycksele"), 63.8258, 20.2630)
                    )
                ),
                StateRegion(
                    name = "Gotland",
                    cities = listOf(
                        CityRegion("Visby & Island Villages", listOf("Visby Innerstad", "Fårösund (Village)", "Ljugarn (Village)", "Burgsvik (Village)"), 57.6348, 18.2948)
                    )
                ),
                StateRegion(
                    name = "Halland",
                    cities = listOf(
                        CityRegion("Halmstad & Varberg", listOf("Halmstad", "Varberg", "Falkenberg", "Tylösand (Village)"), 56.6745, 12.8578)
                    )
                ),
                StateRegion(
                    name = "Jönköping",
                    cities = listOf(
                        CityRegion("Jönköping", listOf("Väster", "Öster", "Huskvarna", "Gränna (Village)"), 57.7826, 14.1618)
                    )
                ),
                StateRegion(
                    name = "Örebro",
                    cities = listOf(
                        CityRegion("Örebro", listOf("Centrum", "Söder", "Nora (Town)", "Askersund"), 59.2753, 15.2134)
                    )
                ),
                StateRegion(
                    name = "Värmland",
                    cities = listOf(
                        CityRegion("Karlstad", listOf("Centrum", "Herrhagen", "Sunne", "Torsby (Village)"), 59.4022, 13.5115)
                    )
                ),
                StateRegion(
                    name = "Södermanland",
                    cities = listOf(
                        CityRegion("Eskilstuna & Nyköping", listOf("Eskilstuna", "Nyköping", "Strängnäs", "Mariefred (Village)"), 59.3712, 16.5098)
                    )
                ),
                StateRegion(
                    name = "Västmanland",
                    cities = listOf(
                        CityRegion("Västerås", listOf("Centrum", "Gideonsberg", "Sala", "Köping"), 59.6099, 16.5448)
                    )
                ),
                StateRegion(
                    name = "Gävleborg",
                    cities = listOf(
                        CityRegion("Gävle", listOf("Söder", "Brynäs", "Sandviken", "Hudiksvall", "Järvsö (Village)"), 60.6749, 17.1413)
                    )
                ),
                StateRegion(
                    name = "Västernorrland",
                    cities = listOf(
                        CityRegion("Sundsvall & High Coast", listOf("Sundsvall Stenstan", "Härnösand", "Örnsköldsvik", "Nordingrå (Village)"), 62.3908, 17.3069)
                    )
                ),
                StateRegion(
                    name = "Kalmar",
                    cities = listOf(
                        CityRegion("Kalmar & Öland", listOf("Kalmar Centrum", "Västervik", "Borgholm", "Byxelkrok (Village)"), 56.6634, 16.3568)
                    )
                ),
                StateRegion(
                    name = "Kronoberg",
                    cities = listOf(
                        CityRegion("Växjö", listOf("Centrum", "Teleborg", "Älmhult", "Kosta (Village)"), 56.8790, 14.8059)
                    )
                ),
                StateRegion(
                    name = "Blekinge",
                    cities = listOf(
                        CityRegion("Karlskrona", listOf("Trossö", "Karlshamn", "Ronneby", "Sölvesborg"), 56.1612, 15.5869)
                    )
                )
            )
        ),

        // NORWAY — All 15 Counties (Fylker), cities, towns & fjord villages (Bygder)
        CountryRegion(
            code = "NO",
            name = "Norway",
            flagEmoji = "🇳🇴",
            currencyCode = "NOK",
            currencySymbol = "kr",
            usesKilometers = true,
            isEuOrNordic = true,
            states = listOf(
                StateRegion(
                    name = "Oslo",
                    cities = listOf(
                        CityRegion("Oslo", listOf("Grünerløkka", "Frogner", "Majorstuen", "Sentrum", "Gamle Oslo", "Aker Brygge", "Sagene", "Nordstrand"), 59.9139, 10.7522)
                    )
                ),
                StateRegion(
                    name = "Akershus",
                    cities = listOf(
                        CityRegion("Bærum & Asker", listOf("Sandvika", "Bekkestua", "Asker", "Drøbak (Town)"), 59.8907, 10.5277),
                        CityRegion("Lillestrøm", listOf("Lillestrøm Sentrum", "Jessheim", "Eidsvoll (Village)"), 59.9560, 11.0504)
                    )
                ),
                StateRegion(
                    name = "Vestland",
                    cities = listOf(
                        CityRegion("Bergen", listOf("Bryggen", "Sandviken", "Nordnes", "Møhlenpris", "Fana"), 60.3913, 5.3221),
                        CityRegion("Voss & Sognefjord Villages", listOf("Vossevangen", "Flåm (Village)", "Aurland (Village)", "Undredal (Village)", "Odda"), 60.8608, 7.1135)
                    )
                ),
                StateRegion(
                    name = "Trøndelag",
                    cities = listOf(
                        CityRegion("Trondheim", listOf("Bakklandet", "Midtbyen", "Solsiden", "Lade", "Byåsen"), 63.4305, 10.3951),
                        CityRegion("Røros & Steinkjer", listOf("Røros (Mining Village)", "Steinkjer", "Stjørdal"), 62.5747, 11.3842)
                    )
                ),
                StateRegion(
                    name = "Rogaland",
                    cities = listOf(
                        CityRegion("Stavanger", listOf("Gamle Stavanger", "Storhaug", "Hinna", "Eiganes"), 58.9700, 5.7331),
                        CityRegion("Sandnes & Haugesund", listOf("Sandnes", "Haugesund", "Skudeneshavn (Village)"), 58.8524, 5.7352)
                    )
                ),
                StateRegion(
                    name = "Troms",
                    cities = listOf(
                        CityRegion("Tromsø", listOf("Sentrum", "Tromsdalen", "Kvaløysletta", "Sommarøy (Village)", "Lyngen (Village)"), 69.6492, 18.9553)
                    )
                ),
                StateRegion(
                    name = "Nordland",
                    cities = listOf(
                        CityRegion("Bodø", listOf("Bodø Sentrum", "Mørkved", "Saltstraumen (Village)"), 67.2804, 14.4049),
                        CityRegion("Lofoten Villages", listOf("Svolvær", "Henningsvær (Village)", "Reine (Village)", "Nusfjord (Village)", "Narvik"), 68.2342, 14.5683)
                    )
                ),
                StateRegion(
                    name = "Møre og Romsdal",
                    cities = listOf(
                        CityRegion("Ålesund & Fjord Villages", listOf("Ålesund Sentrum", "Molde", "Kristiansund", "Geiranger (Village)", "Valldal (Village)"), 62.4722, 6.1495)
                    )
                ),
                StateRegion(
                    name = "Innlandet",
                    cities = listOf(
                        CityRegion("Lillehammer & Hamar", listOf("Lillehammer", "Hamar", "Gjøvik", "Beitostølen (Village)", "Lom (Village)"), 61.1153, 10.4662)
                    )
                ),
                StateRegion(
                    name = "Agder",
                    cities = listOf(
                        CityRegion("Kristiansand & Arendal", listOf("Posebyen", "Arendal", "Grimstad", "Risør (Village)"), 58.1599, 8.0182)
                    )
                ),
                StateRegion(
                    name = "Vestfold",
                    cities = listOf(
                        CityRegion("Tønsberg & Sandefjord", listOf("Tønsberg", "Sandefjord", "Larvik", "Åsgårdstrand (Village)"), 59.2675, 10.4076)
                    )
                ),
                StateRegion(
                    name = "Telemark",
                    cities = listOf(
                        CityRegion("Skien & Porsgrunn", listOf("Skien", "Porsgrunn", "Notodden", "Rjukan (Village)", "Kragerø"), 59.2096, 9.6090)
                    )
                ),
                StateRegion(
                    name = "Østfold",
                    cities = listOf(
                        CityRegion("Fredrikstad & Moss", listOf("Gamlebyen Fredrikstad", "Sarpsborg", "Moss", "Halden", "Hvaler (Villages)"), 59.2181, 10.9298)
                    )
                ),
                StateRegion(
                    name = "Buskerud",
                    cities = listOf(
                        CityRegion("Drammen & Geilo", listOf("Drammen", "Kongsberg", "Hønefoss", "Geilo (Village)", "Gol (Village)"), 59.7440, 10.2045)
                    )
                ),
                StateRegion(
                    name = "Finnmark",
                    cities = listOf(
                        CityRegion("Alta & Arctic Villages", listOf("Alta", "Hammerfest", "Kirkenes", "Honningsvåg (Village)", "Bugøynes (Village)"), 69.9689, 23.2717)
                    )
                )
            )
        ),

        // FINLAND — Regions (Maakunnat), cities, towns & villages (Kylät)
        CountryRegion(
            code = "FI",
            name = "Finland",
            flagEmoji = "🇫🇮",
            currencyCode = "EUR",
            currencySymbol = "€",
            usesKilometers = true,
            isEuOrNordic = true,
            states = listOf(
                StateRegion(
                    name = "Uusimaa",
                    cities = listOf(
                        CityRegion("Helsinki", listOf("Kallio", "Punavuori", "Kamppi", "Töölö", "Kruununhaka", "Lauttasaari", "Vallila"), 60.1699, 24.9384),
                        CityRegion("Espoo", listOf("Tapiola", "Leppävaara", "Matinkylä", "Otaniemi", "Nuuksio (Village)"), 60.2055, 24.6559),
                        CityRegion("Vantaa", listOf("Tikkurila", "Myyrmäki", "Aviapolis"), 60.2934, 25.0378),
                        CityRegion("Porvoo & Fiskars Villages", listOf("Old Porvoo", "Fiskars (Village)", "Billnäs (Village)", "Hanko"), 60.3932, 25.6651)
                    )
                ),
                StateRegion(
                    name = "Pirkanmaa",
                    cities = listOf(
                        CityRegion("Tampere", listOf("Tammela", "Keskusta", "Pyynikki", "Hervanta", "Pispala"), 61.4978, 23.7610),
                        CityRegion("Nokia & Mänttä", listOf("Nokia", "Valkeakoski", "Mänttä (Town)", "Ruovesi (Village)"), 61.4767, 23.5053)
                    )
                ),
                StateRegion(
                    name = "Southwest Finland",
                    cities = listOf(
                        CityRegion("Turku", listOf("Kupittaa", "Keskusta", "Portsa", "Hirvensalo"), 60.4518, 22.2666),
                        CityRegion("Naantali & Archipelago Villages", listOf("Naantali Old Town", "Korpo (Village)", "Nauvo (Village)", "Salo"), 60.4673, 22.0243)
                    )
                ),
                StateRegion(
                    name = "North Ostrobothnia",
                    cities = listOf(
                        CityRegion("Oulu", listOf("Keskusta", "Tuira", "Linnanmaa", "Pikisaari", "Hailuoto (Island Village)"), 65.0121, 25.4651),
                        CityRegion("Kuusamo & Ruka", listOf("Kuusamo", "Ruka (Village)", "Kalajoki"), 65.9646, 29.1892)
                    )
                ),
                StateRegion(
                    name = "Lapland",
                    cities = listOf(
                        CityRegion("Rovaniemi", listOf("Keskusta", "Ounasvaara", "Napapiiri (Arctic Circle Village)"), 66.5039, 25.7294),
                        CityRegion("Inari & Ski Villages", listOf("Inari (Village)", "Saariselkä (Village)", "Sirkka / Levi (Village)", "Ylläsjärvi (Village)", "Tornio"), 68.9059, 27.0275)
                    )
                ),
                StateRegion(
                    name = "Central Finland",
                    cities = listOf(
                        CityRegion("Jyväskylä", listOf("Keskusta", "Lutakko", "Kuokkala", "Petäjävesi (Village)"), 62.2426, 25.7473)
                    )
                ),
                StateRegion(
                    name = "North Savo",
                    cities = listOf(
                        CityRegion("Kuopio", listOf("Keskusta", "Puijo", "Saaristokaupunki", "Tahko (Village)"), 62.8924, 27.6770)
                    )
                ),
                StateRegion(
                    name = "South Savo",
                    cities = listOf(
                        CityRegion("Savonlinna & Mikkeli", listOf("Savonlinna", "Mikkeli", "Punkaharju (Village)"), 61.8685, 28.8799)
                    )
                ),
                StateRegion(
                    name = "South Karelia",
                    cities = listOf(
                        CityRegion("Lappeenranta", listOf("Keskusta", "Linnoitus", "Imatra", "Taipalsaari (Village)"), 61.0587, 28.1887)
                    )
                ),
                StateRegion(
                    name = "Satakunta",
                    cities = listOf(
                        CityRegion("Pori & Rauma", listOf("Pori", "Old Rauma", "Yyteri (Village)"), 61.4851, 21.7974)
                    )
                ),
                StateRegion(
                    name = "Ostrobothnia",
                    cities = listOf(
                        CityRegion("Vaasa", listOf("Keskusta", "Palosaari", "Korsholm", "Kristinestad (Town)"), 63.0951, 21.6165)
                    )
                ),
                StateRegion(
                    name = "Åland",
                    cities = listOf(
                        CityRegion("Mariehamn", listOf("Mariehamn Centre", "Eckerö (Village)", "Kökar (Village)"), 60.0973, 19.9348)
                    )
                )
            )
        ),

        // EU COUNTRIES
        CountryRegion(
            code = "FR",
            name = "France",
            flagEmoji = "🇫🇷",
            currencyCode = "EUR",
            currencySymbol = "€",
            usesKilometers = true,
            isEuOrNordic = true,
            states = listOf(
                StateRegion("Île-de-France", listOf(CityRegion("Paris", listOf("Le Marais", "Montmartre", "Saint-Germain", "Bastille", "Canal Saint-Martin", "Versailles", "Barbizon (Village)"), 48.8566, 2.3522))),
                StateRegion("Auvergne-Rhône-Alpes", listOf(CityRegion("Lyon", listOf("Presqu'île", "Croix-Rousse", "Vieux Lyon", "Part-Dieu", "Annecy", "Chamonix (Village)"), 45.7640, 4.8357))),
                StateRegion("Provence-Alpes-Côte d'Azur", listOf(CityRegion("Marseille & Nice", listOf("Le Panier", "Aix-en-Provence", "Nice Vieux-Port", "Gordes (Village)", "Èze (Village)"), 43.2965, 5.3698))),
                StateRegion("Occitanie", listOf(CityRegion("Toulouse & Montpellier", listOf("Capitole", "Montpellier Écusson", "Carcassonne", "Rocamadour (Village)"), 43.6047, 1.4442))),
                StateRegion("Nouvelle-Aquitaine", listOf(CityRegion("Bordeaux", listOf("Chartrons", "Saint-Pierre", "Arcachon", "Saint-Émilion (Village)"), 44.8378, -0.5792))),
                StateRegion("Grand Est", listOf(CityRegion("Strasbourg & Alsace Villages", listOf("Grande Île", "Colmar", "Riquewihr (Village)", "Eguisheim (Village)"), 48.5734, 7.7521)))
            )
        ),
        CountryRegion(
            code = "NL",
            name = "Netherlands",
            flagEmoji = "🇳🇱",
            currencyCode = "EUR",
            currencySymbol = "€",
            usesKilometers = true,
            isEuOrNordic = true,
            states = listOf(
                StateRegion("North Holland", listOf(CityRegion("Amsterdam", listOf("Jordaan", "De Pijp", "Centrum", "Amsterdam-Noord", "Oud-West", "Haarlem", "Volendam (Village)", "Zaanse Schans (Village)"), 52.3676, 4.9041))),
                StateRegion("South Holland", listOf(CityRegion("Rotterdam & The Hague", listOf("Kralingen", "Kop van Zuid", "Delfshaven", "Den Haag Centrum", "Delft", "Kinderdijk (Village)"), 51.9244, 4.4777))),
                StateRegion("Utrecht", listOf(CityRegion("Utrecht", listOf("Binnenstad", "Lombok", "Oudewater (Town)"), 52.0907, 5.1214))),
                StateRegion("Overijssel", listOf(CityRegion("Zwolle & Giethoorn", listOf("Zwolle", "Enschede", "Giethoorn (Village)"), 52.7397, 6.0777))),
                StateRegion("North Brabant", listOf(CityRegion("Eindhoven", listOf("Strijp-S", "Centrum", "'s-Hertogenbosch", "Breda"), 51.4416, 5.4697)))
            )
        ),
        CountryRegion(
            code = "DK",
            name = "Denmark",
            flagEmoji = "🇩🇰",
            currencyCode = "DKK",
            currencySymbol = "kr",
            usesKilometers = true,
            isEuOrNordic = true,
            states = listOf(
                StateRegion("Capital Region", listOf(CityRegion("Copenhagen", listOf("Vesterbro", "Nørrebro", "Østerbro", "Indre By", "Frederiksberg", "Dragør (Village)", "Tisvildeleje (Village)"), 55.6761, 12.5683))),
                StateRegion("Central Jutland", listOf(CityRegion("Aarhus", listOf("Frederiksbjerg", "Latinerkvarteret", "Trøjborg", "Ebeltoft (Village)", "Silkeborg"), 56.1629, 10.2039))),
                StateRegion("North Jutland", listOf(CityRegion("Aalborg & Skagen", listOf("Aalborg Centrum", "Skagen (Town)", "Løkken (Village)"), 57.0488, 9.9217))),
                StateRegion("Southern Denmark", listOf(CityRegion("Odense & Ærø", listOf("Odense C", "Ribe (Town)", "Ærøskøbing (Village)"), 55.4038, 10.4024)))
            )
        ),
        CountryRegion(
            code = "IE",
            name = "Ireland",
            flagEmoji = "🇮🇪",
            currencyCode = "EUR",
            currencySymbol = "€",
            usesKilometers = true,
            isEuOrNordic = true,
            states = listOf(
                StateRegion("Leinster", listOf(CityRegion("Dublin", listOf("Ranelagh", "Temple Bar", "Rathmines", "Docklands", "Portobello", "Howth (Village)", "Dalkey (Village)"), 53.3498, -6.2603))),
                StateRegion("Munster", listOf(CityRegion("Cork & Kerry", listOf("Cork City Centre", "Douglas", "Kinsale (Town)", "Dingle (Village)", "Adare (Village)"), 51.8985, -8.4756))),
                StateRegion("Connacht", listOf(CityRegion("Galway", listOf("Latin Quarter", "Salthill", "Clifden (Town)", "Cong (Village)"), 53.2707, -9.0568)))
            )
        ),
        CountryRegion(
            code = "ES",
            name = "Spain",
            flagEmoji = "🇪🇸",
            currencyCode = "EUR",
            currencySymbol = "€",
            usesKilometers = true,
            isEuOrNordic = true,
            states = listOf(
                StateRegion("Community of Madrid", listOf(CityRegion("Madrid", listOf("Salamanca", "Malasaña", "Chamberí", "Retiro", "Chinchón (Village)"), 40.4168, -3.7038))),
                StateRegion("Catalonia", listOf(CityRegion("Barcelona", listOf("Eixample", "Gràcia", "El Born", "Poblenou", "Sitges", "Cadaqués (Village)"), 41.3874, 2.1686))),
                StateRegion("Andalusia", listOf(CityRegion("Seville & Granada", listOf("Triana", "Santa Cruz", "Málaga Centro", "Ronda (Town)", "Frigiliana (Village)"), 37.3891, -5.9845))),
                StateRegion("Valencian Community", listOf(CityRegion("Valencia", listOf("Ruzafa", "El Carmen", "Altea (Village)", "Peñíscola (Village)"), 39.4699, -0.3763)))
            )
        ),
        CountryRegion(
            code = "IT",
            name = "Italy",
            flagEmoji = "🇮🇹",
            currencyCode = "EUR",
            currencySymbol = "€",
            usesKilometers = true,
            isEuOrNordic = true,
            states = listOf(
                StateRegion("Lombardy", listOf(CityRegion("Milan", listOf("Brera", "Navigli", "Porta Romana", "Isola", "Bellagio (Village)", "Bergamo"), 45.4642, 9.1900))),
                StateRegion("Lazio", listOf(CityRegion("Rome", listOf("Trastevere", "Prati", "Monti", "Testaccio", "Civita di Bagnoregio (Village)"), 41.9028, 12.4964))),
                StateRegion("Tuscany", listOf(CityRegion("Florence & Siena", listOf("Santo Spirito", "Santa Croce", "Siena", "San Gimignano (Village)", "Montalcino (Village)"), 43.7696, 11.2558))),
                StateRegion("Veneto", listOf(CityRegion("Venice & Verona", listOf("Dorsoduro", "Cannaregio", "Verona", "Burano (Village)"), 45.4408, 12.3155)))
            )
        ),
        CountryRegion(
            code = "AT",
            name = "Austria",
            flagEmoji = "🇦🇹",
            currencyCode = "EUR",
            currencySymbol = "€",
            usesKilometers = true,
            isEuOrNordic = true,
            states = listOf(
                StateRegion("Vienna", listOf(CityRegion("Vienna", listOf("Neubau", "Leopoldstadt", "Innere Stadt", "Mariahilf", "Grinzing (Village)"), 48.2082, 16.3738))),
                StateRegion("Salzburg", listOf(CityRegion("Salzburg & Lake Villages", listOf("Altstadt", "Nonntal", "Maxglan", "Zell am See", "St. Gilgen (Village)"), 47.8095, 13.0550))),
                StateRegion("Upper Austria", listOf(CityRegion("Linz & Hallstatt", listOf("Linz Innenstadt", "Hallstatt (Village)", "Bad Ischl"), 47.5622, 13.6493))),
                StateRegion("Tyrol", listOf(CityRegion("Innsbruck", listOf("Altstadt", "Wilten", "Alpbach (Village)", "Kitzbühel"), 47.2692, 11.4041)))
            )
        ),
        CountryRegion(
            code = "PL",
            name = "Poland",
            flagEmoji = "🇵🇱",
            currencyCode = "PLN",
            currencySymbol = "zł",
            usesKilometers = true,
            isEuOrNordic = true,
            states = listOf(
                StateRegion("Masovia", listOf(CityRegion("Warsaw", listOf("Mokotów", "Śródmieście", "Żoliborz", "Praga-Północ", "Kazimierz Dolny (Village)"), 52.2297, 21.0122))),
                StateRegion("Lesser Poland", listOf(CityRegion("Kraków & Tatra Villages", listOf("Kazimierz", "Stare Miasto", "Podgórze", "Zakopane", "Chochołów (Village)"), 50.0647, 19.9450))),
                StateRegion("Pomerania", listOf(CityRegion("Gdańsk & Hel", listOf("Gdańsk Główny", "Wrzeszcz", "Sopot", "Hel (Village)"), 54.3520, 18.6466)))
            )
        ),
        CountryRegion(
            code = "BE",
            name = "Belgium",
            flagEmoji = "🇧🇪",
            currencyCode = "EUR",
            currencySymbol = "€",
            usesKilometers = true,
            isEuOrNordic = true,
            states = listOf(
                StateRegion("Brussels", listOf(CityRegion("Brussels", listOf("Ixelles", "Saint-Gilles", "Uccle", "Etterbeek"), 50.8503, 4.3517))),
                StateRegion("Flanders", listOf(CityRegion("Antwerp & Ghent", listOf("Antwerp Zuid", "Ghent Patershol", "Bruges", "Damme (Village)"), 51.2194, 4.4025))),
                StateRegion("Wallonia", listOf(CityRegion("Liège & Ardennes Villages", listOf("Liège", "Namur", "Durbuy (Village)", "Dinant"), 50.6326, 5.5797)))
            )
        ),
        CountryRegion(
            code = "PT",
            name = "Portugal",
            flagEmoji = "🇵🇹",
            currencyCode = "EUR",
            currencySymbol = "€",
            usesKilometers = true,
            isEuOrNordic = true,
            states = listOf(
                StateRegion("Lisbon", listOf(CityRegion("Lisbon", listOf("Príncipe Real", "Chiado", "Alfama", "Cascais", "Sintra (Village)"), 38.7223, -9.1393))),
                StateRegion("Porto", listOf(CityRegion("Porto", listOf("Ribeira", "Cedofeita", "Foz do Douro", "Pinhão (Village)"), 41.1579, -8.6291))),
                StateRegion("Algarve", listOf(CityRegion("Faro & Lagos", listOf("Faro", "Lagos", "Tavira", "Alte (Village)"), 37.0194, -7.9304)))
            )
        ),
        CountryRegion(
            code = "US",
            name = "United States",
            flagEmoji = "🇺🇸",
            currencyCode = "USD",
            currencySymbol = "$",
            usesKilometers = false,
            isEuOrNordic = false,
            states = listOf(
                StateRegion(
                    name = "California",
                    cities = listOf(
                        CityRegion("San Francisco", listOf("Mission District", "SoMa", "Sunset", "Noe Valley", "Hayes Valley"), 37.7749, -122.4194),
                        CityRegion("Los Angeles", listOf("Silver Lake", "Santa Monica", "Pasadena", "Venice", "Downtown LA"), 34.0522, -118.2437),
                        CityRegion("San Diego", listOf("North Park", "La Jolla", "Gaslamp", "Pacific Beach"), 32.7157, -117.1611)
                    )
                ),
                StateRegion(
                    name = "New York",
                    cities = listOf(
                        CityRegion("New York City", listOf("Brooklyn", "Manhattan", "Queens", "Astoria", "Williamsburg"), 40.7128, -74.0060),
                        CityRegion("Buffalo", listOf("Elmwood Village", "Allentown", "North Buffalo"), 42.8864, -78.8784)
                    )
                ),
                StateRegion(
                    name = "Texas",
                    cities = listOf(
                        CityRegion("Austin", listOf("South Congress", "East Austin", "Zilker", "Mueller"), 30.2672, -97.7431),
                        CityRegion("Dallas", listOf("Uptown", "Bishop Arts", "Deep Ellum", "Lakewood"), 32.7767, -96.7970),
                        CityRegion("Houston", listOf("Montrose", "The Heights", "Midtown", "Rice Village"), 29.7604, -95.3698)
                    )
                ),
                StateRegion(
                    name = "Washington",
                    cities = listOf(
                        CityRegion("Seattle", listOf("Capitol Hill", "Ballard", "Fremont", "Queen Anne"), 47.6062, -122.3321),
                        CityRegion("Tacoma", listOf("Proctor", "Stadium District", "North End"), 47.2529, -122.4443)
                    )
                ),
                StateRegion(
                    name = "Illinois",
                    cities = listOf(
                        CityRegion("Chicago", listOf("Lincoln Park", "Wicker Park", "Logan Square", "Hyde Park"), 41.8781, -87.6298)
                    )
                )
            )
        ),
        CountryRegion(
            code = "CA",
            name = "Canada",
            flagEmoji = "🇨🇦",
            currencyCode = "CAD",
            currencySymbol = "CA$",
            usesKilometers = true,
            isEuOrNordic = false,
            states = listOf(
                StateRegion("Ontario", listOf(CityRegion("Toronto", listOf("Downtown", "Queen West", "The Annex", "Leslieville"), 43.6532, -79.3832), CityRegion("Ottawa", listOf("ByWard Market", "Glebe", "Westboro"), 45.4215, -75.6972))),
                StateRegion("British Columbia", listOf(CityRegion("Vancouver", listOf("Kitsilano", "Mount Pleasant", "Yaletown", "Commercial Drive"), 49.2827, -123.1207))),
                StateRegion("Quebec", listOf(CityRegion("Montreal", listOf("Plateau-Mont-Royal", "Mile End", "Griffintown", "Old Montreal"), 45.5017, -73.5673)))
            )
        ),
        CountryRegion(
            code = "AU",
            name = "Australia",
            flagEmoji = "🇦🇺",
            currencyCode = "AUD",
            currencySymbol = "A$",
            usesKilometers = true,
            isEuOrNordic = false,
            states = listOf(
                StateRegion("New South Wales", listOf(CityRegion("Sydney", listOf("Surry Hills", "Newtown", "Bondi", "Parramatta"), -33.8688, 151.2093))),
                StateRegion("Victoria", listOf(CityRegion("Melbourne", listOf("Fitzroy", "Carlton", "South Yarra", "St Kilda"), -37.8136, 144.9631))),
                StateRegion("Queensland", listOf(CityRegion("Brisbane", listOf("New Farm", "West End", "Paddington", "South Bank"), -27.4698, 153.0251)))
            )
        ),
        CountryRegion(
            code = "SG",
            name = "Singapore",
            flagEmoji = "🇸🇬",
            currencyCode = "SGD",
            currencySymbol = "S$",
            usesKilometers = true,
            isEuOrNordic = false,
            states = listOf(
                StateRegion("Central Region", listOf(CityRegion("Singapore", listOf("Tiong Bahru", "Orchard", "Toa Payoh", "Bishan", "Bugis"), 1.3521, 103.8198))),
                StateRegion("East Region", listOf(CityRegion("Tampines & Bedok", listOf("Tampines", "Bedok", "Pasir Ris", "Katong"), 1.3496, 103.9568))),
                StateRegion("West Region", listOf(CityRegion("Jurong & Clementi", listOf("Jurong East", "Clementi", "Bukit Batok"), 1.3329, 103.7436)))
            )
        ),
        CountryRegion(
            code = "IN",
            name = "India",
            flagEmoji = "🇮🇳",
            currencyCode = "INR",
            currencySymbol = "₹",
            usesKilometers = true,
            isEuOrNordic = false,
            states = listOf(
                StateRegion("Karnataka", listOf(CityRegion("Bengaluru", listOf("Indiranagar", "Koramangala", "Jayanagar", "Whitefield", "HSR Layout"), 12.9716, 77.5946))),
                StateRegion("Maharashtra", listOf(CityRegion("Mumbai", listOf("Bandra", "Andheri", "Powai", "Colaba"), 19.0760, 72.8777), CityRegion("Pune", listOf("Koregaon Park", "Kothrud", "Baner"), 18.5204, 73.8567))),
                StateRegion("Delhi NCR", listOf(CityRegion("New Delhi", listOf("Hauz Khas", "Connaught Place", "Saket", "Dwarka"), 28.6139, 77.2090))),
                StateRegion("Telangana", listOf(CityRegion("Hyderabad", listOf("Jubilee Hills", "Banjara Hills", "Gachibowli", "Madhapur"), 17.3850, 78.4867)))
            )
        ),
        CountryRegion(
            code = "CH",
            name = "Switzerland",
            flagEmoji = "🇨🇭",
            currencyCode = "CHF",
            currencySymbol = "CHF",
            usesKilometers = true,
            isEuOrNordic = false,
            states = listOf(
                StateRegion("Zurich", listOf(CityRegion("Zurich", listOf("Kreis 4", "Kreis 5", "Enge", "Oerlikon"), 47.3769, 8.5417))),
                StateRegion("Geneva", listOf(CityRegion("Geneva", listOf("Carouge", "Eaux-Vives", "Pâquis"), 46.2044, 6.1432))),
                StateRegion("Bern", listOf(CityRegion("Bern", listOf("Altstadt", "Breitenrain", "Länggasse"), 46.9480, 7.4474)))
            )
        )
    )

    val featuredCountryCodes: List<String> = listOf("US", "DE", "GB", "MY", "SE", "NO", "FI", "SG", "IN", "CA", "AU")

    fun defaultCountryCode(locale: Locale = Locale.getDefault()): String {
        val localeCountry = locale.country.trim().uppercase(Locale.US)
        if (localeCountry.isNotEmpty() && findCountry(localeCountry) != null) {
            return localeCountry
        }
        return "US"
    }

    fun defaultCountry(locale: Locale = Locale.getDefault()): CountryRegion =
        findCountry(defaultCountryCode(locale)) ?: countries.first()

    fun orderedCountries(): List<CountryRegion> {
        val localCode = defaultCountryCode()
        val orderedCodes = listOf(localCode) + featuredCountryCodes.filter { it != localCode }
        val featured = orderedCodes.mapNotNull { findCountry(it) }
        val others = countries.filter { it.code !in orderedCodes }
        return featured + others
    }

    fun findCountry(code: String?): CountryRegion? {
        val clean = code?.trim()?.uppercase(Locale.US) ?: return null
        return countries.firstOrNull { it.code.equals(clean, ignoreCase = true) }
    }

    fun findCountryByNameOrCode(raw: String?): CountryRegion? {
        val clean = raw?.trim() ?: return null
        if (clean.isEmpty()) return null
        return countries.firstOrNull {
            it.code.equals(clean, ignoreCase = true) || it.name.equals(clean, ignoreCase = true)
        }
    }

    fun statesFor(countryCode: String?): List<StateRegion> =
        findCountry(countryCode)?.states.orEmpty()

    fun citiesFor(countryCode: String?, stateName: String?): List<CityRegion> {
        val states = statesFor(countryCode)
        return if (stateName.isNullOrBlank()) {
            states.flatMap { it.cities }
        } else {
            states.firstOrNull { it.name.equals(stateName, ignoreCase = true) }?.cities.orEmpty()
        }
    }

    fun localitiesFor(countryCode: String?, stateName: String?, cityName: String?): List<String> {
        val cities = citiesFor(countryCode, stateName)
        return if (cityName.isNullOrBlank()) {
            emptyList()
        } else {
            cities.firstOrNull { it.name.equals(cityName, ignoreCase = true) }?.localities.orEmpty()
        }
    }

    fun findCity(countryCode: String?, stateName: String?, cityName: String?): CityRegion? {
        if (cityName.isNullOrBlank()) return null
        return citiesFor(countryCode, stateName).firstOrNull { it.name.equals(cityName, ignoreCase = true) }
            ?: citiesFor(countryCode, null).firstOrNull { it.name.equals(cityName, ignoreCase = true) }
    }

    fun currencyCodeForCountry(countryCode: String?): String =
        findCountry(countryCode)?.currencyCode ?: defaultCountry().currencyCode

    fun inferCurrencyCode(
        listingCurrencyCode: String? = null,
        priceLabel: String? = null,
        countryCode: String? = null
    ): String {
        val explicit = listingCurrencyCode?.trim()?.uppercase(Locale.US)?.takeIf { it.isNotEmpty() }
        if (explicit != null) return explicit
        val fromCountry = findCountry(countryCode)?.currencyCode
        if (!fromCountry.isNullOrBlank()) return fromCountry
        val label = priceLabel?.trim().orEmpty()
        return when {
            label.contains("€") -> "EUR"
            label.contains("£") -> "GBP"
            label.contains("RM", ignoreCase = true) -> "MYR"
            label.contains("CA$", ignoreCase = true) -> "CAD"
            label.contains("A$", ignoreCase = true) -> "AUD"
            label.contains("S$", ignoreCase = true) -> "SGD"
            label.contains("₹") -> "INR"
            label.contains("CHF", ignoreCase = true) -> "CHF"
            label.contains("kr", ignoreCase = true) -> "SEK"
            label.contains("zł") -> "PLN"
            label.contains("$") -> "USD"
            else -> defaultCountry().currencyCode
        }
    }

    fun currencySymbolFor(currencyCode: String?, countryCode: String? = null): String {
        val resolvedCode = currencyCode?.takeIf { it.isNotBlank() }
            ?: findCountry(countryCode)?.currencyCode
            ?: defaultCountry().currencyCode
        return when (resolvedCode.uppercase(Locale.US)) {
            "EUR" -> "€"
            "GBP" -> "£"
            "MYR" -> "RM"
            "SEK", "NOK", "DKK" -> "kr"
            "PLN" -> "zł"
            "USD" -> "$"
            "CAD" -> "CA$"
            "AUD" -> "A$"
            "SGD" -> "S$"
            "INR" -> "₹"
            "CHF" -> "CHF"
            else -> runCatching { Currency.getInstance(resolvedCode).symbol }.getOrDefault(resolvedCode)
        }
    }

    fun usesKilometers(countryCode: String?): Boolean =
        findCountry(countryCode)?.usesKilometers ?: (defaultCountryCode() != "US")

    fun distanceUnitLabel(countryCode: String?): String =
        if (usesKilometers(countryCode)) "km" else "mi"

    fun areaUnitLabel(countryCode: String?): String {
        val code = countryCode?.trim()?.uppercase(Locale.US).orEmpty().ifBlank { defaultCountryCode() }
        return if (code in setOf("US", "GB", "CA", "MY", "SG", "IN")) "sq ft" else "m²"
    }

    fun landAreaUnitLabel(countryCode: String?): String {
        val code = countryCode?.trim()?.uppercase(Locale.US).orEmpty().ifBlank { defaultCountryCode() }
        return when (code) {
            "SG" -> "sq ft"
            "US", "GB", "CA", "MY", "IN" -> "acres"
            else -> "m² / ha"
        }
    }

    fun roomCountHint(countryCode: String?): String {
        val code = countryCode?.trim()?.uppercase(Locale.US).orEmpty().ifBlank { defaultCountryCode() }
        return when (code) {
            "IN" -> "BHK"
            "DE", "AT", "CH" -> "Zimmer"
            "SE", "NO", "DK" -> "Rum / Rom"
            else -> "Bedrooms"
        }
    }

    fun energyCertificateLabel(countryCode: String?): String? {
        val code = countryCode?.trim()?.uppercase(Locale.US).orEmpty().ifBlank { defaultCountryCode() }
        return when (code) {
            "DE", "AT" -> "Energieausweis"
            "CH" -> "GEAK Rating"
            "GB", "PL", "BE" -> "EPC Rating"
            "FR" -> "DPE Rating"
            "NL" -> "Energielabel"
            "IE" -> "BER Rating"
            "IT" -> "APE Class"
            "ES", "PT" -> "CEE Rating"
            "SE", "NO", "FI", "DK" -> "Energy Class"
            else -> null
        }
    }

    fun vehicleInspectionLabel(countryCode: String?): String {
        val code = countryCode?.trim()?.uppercase(Locale.US).orEmpty().ifBlank { defaultCountryCode() }
        return when (code) {
            "DE", "AT" -> "TÜV / HU"
            "CH" -> "MFK Inspection"
            "GB" -> "MOT Status"
            "IE" -> "NCT Expiry"
            "FR" -> "Contrôle Technique"
            "NL", "BE" -> "APK / Inspection"
            "ES" -> "ITV Status"
            "IT" -> "Revisione"
            "PT" -> "Inspeção (IPO)"
            "PL" -> "Przegląd"
            "SE" -> "Besiktning"
            "FI" -> "Katsastus"
            "NO" -> "EU-kontroll"
            "DK" -> "Syn Status"
            "MY" -> "Puspakom / Ownership"
            "SG" -> "COE Remaining"
            "AU" -> "Rego Expiry"
            "IN" -> "Owner Serial"
            else -> "Title Status"
        }
    }

    fun formatCurrencyAmount(
        amount: Double,
        currencyCode: String?,
        countryCode: String? = null
    ): String {
        val resolved = currencyCode?.takeIf { it.isNotBlank() }
            ?: findCountry(countryCode)?.currencyCode
            ?: "USD"
        val isWhole = amount % 1.0 == 0.0
        val numberFormat = NumberFormat.getNumberInstance(Locale.US).apply {
            minimumFractionDigits = if (isWhole) 0 else 2
            maximumFractionDigits = if (isWhole) 0 else 2
        }
        val numStr = numberFormat.format(amount)
        return when (resolved.uppercase(Locale.US)) {
            "EUR" -> "€$numStr"
            "GBP" -> "£$numStr"
            "MYR" -> "RM $numStr"
            "SEK", "NOK", "DKK" -> "$numStr kr"
            "PLN" -> "$numStr zł"
            "USD" -> "$$numStr"
            "CAD" -> "CA$$numStr"
            "AUD" -> "A$$numStr"
            "SGD" -> "S$$numStr"
            "INR" -> "₹$numStr"
            "CHF" -> "CHF $numStr"
            else -> "$resolved $numStr"
        }
    }

    fun formatLocationLine(
        countryCode: String,
        countryName: String,
        state: String,
        city: String,
        locality: String,
        fallbackLocation: String,
        includeFlag: Boolean = true
    ): String {
        val country = findCountry(countryCode)
        val resolvedCountryName = countryName.ifBlank { country?.name.orEmpty() }
        val flagPrefix = if (includeFlag && country != null) "${country.flagEmoji} " else ""
        val areaParts = listOf(locality, city, state)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase(Locale.US) }

        return when {
            areaParts.isNotEmpty() && resolvedCountryName.isNotEmpty() ->
                "$flagPrefix${areaParts.joinToString(", ")} · $resolvedCountryName"
            areaParts.isNotEmpty() ->
                areaParts.joinToString(", ")
            resolvedCountryName.isNotEmpty() && fallbackLocation.isNotBlank() ->
                "$flagPrefix${fallbackLocation.trim()} · $resolvedCountryName"
            resolvedCountryName.isNotEmpty() ->
                "$flagPrefix$resolvedCountryName"
            else -> fallbackLocation.ifBlank { "Local Area" }
        }
    }

    fun formatShortLocation(
        countryCode: String,
        countryName: String,
        city: String,
        locality: String,
        fallbackLocation: String
    ): String {
        val country = findCountry(countryCode)
        val resolvedCountry = countryName.ifBlank { country?.name.orEmpty() }
        val flag = country?.flagEmoji?.let { "$it " }.orEmpty()
        val area = listOf(locality, city)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase(Locale.US) }
            .joinToString(", ")
            .ifBlank { fallbackLocation.trim() }

        return when {
            area.isNotEmpty() && resolvedCountry.isNotEmpty() -> "$flag$area, $resolvedCountry"
            area.isNotEmpty() -> area
            resolvedCountry.isNotEmpty() -> "$flag$resolvedCountry"
            else -> "Local Area"
        }
    }

    fun computeDefaultLocationName(
        locality: String,
        city: String,
        state: String,
        fallback: String = ""
    ): String {
        val parts = listOf(locality, city, state)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase(Locale.US) }
        return if (parts.isNotEmpty()) parts.take(2).joinToString(", ") else fallback
    }

    private fun usdExchangeRateFor(currencyCode: String): Double =
        when (currencyCode.trim().uppercase(Locale.US)) {
            "EUR" -> 0.92
            "GBP" -> 0.79
            "MYR" -> 4.45
            "SEK" -> 10.50
            "NOK" -> 10.80
            "DKK" -> 6.85
            "PLN" -> 3.95
            "CAD" -> 1.38
            "AUD" -> 1.54
            "SGD" -> 1.34
            "INR" -> 84.50
            "CHF" -> 0.88
            else -> 1.0
        }

    fun convertFromUsd(usdAmount: Double, currencyCode: String?, countryCode: String? = null): Double {
        if (usdAmount <= 0.0) return 0.0
        val resolved = currencyCode?.takeIf { it.isNotBlank() }
            ?: findCountry(countryCode)?.currencyCode
            ?: "USD"
        val raw = usdAmount * usdExchangeRateFor(resolved)
        return when (resolved.uppercase(Locale.US)) {
            "SEK", "NOK", "DKK", "PLN", "MYR", "INR" -> kotlin.math.round(raw)
            else -> kotlin.math.round(raw * 100.0) / 100.0
        }
    }

    fun formatConvertedUsdPrice(
        usdAmount: Double,
        currencyCode: String?,
        countryCode: String? = null
    ): String {
        val resolved = currencyCode?.takeIf { it.isNotBlank() }
            ?: findCountry(countryCode)?.currencyCode
            ?: "USD"
        val converted = convertFromUsd(usdAmount, resolved, countryCode)
        return formatCurrencyAmount(converted, resolved, countryCode)
    }

    fun safeMeetupZonesFor(
        countryCode: String?,
        cityName: String?,
        fallbackNeighborhood: String,
        fallbackLat: Double?,
        fallbackLon: Double?
    ): List<SafeMeetupZone> {
        val resolvedCountry = findCountry(countryCode) ?: defaultCountry()
        val city = findCity(resolvedCountry.code, null, cityName)
            ?: resolvedCountry.states.firstOrNull()?.cities?.firstOrNull()
        val baseLat = fallbackLat ?: city?.latitude ?: 0.0
        val baseLon = fallbackLon ?: city?.longitude ?: 0.0
        val areaLabel = city?.name?.ifBlank { null }
            ?: fallbackNeighborhood.ifBlank { resolvedCountry.name }

        return listOf(
            SafeMeetupZone(
                id = "safe_police_${areaLabel.lowercase(Locale.US).replace(Regex("[^a-z0-9]+"), "_")}",
                name = "$areaLabel Police Precinct Safe-Exchange Zone",
                zoneType = "24/7 Monitored Station Lobby",
                areaLabel = areaLabel,
                safetyNote = "Public CCTV, staffed desk, well-lit entry for cash or verified safe-meetup handoff.",
                latitude = baseLat + 0.004,
                longitude = baseLon + 0.003
            ),
            SafeMeetupZone(
                id = "safe_civic_${areaLabel.lowercase(Locale.US).replace(Regex("[^a-z0-9]+"), "_")}",
                name = "$areaLabel Civic Plaza / Town Hall Entrance",
                zoneType = "Busy Public Square",
                areaLabel = areaLabel,
                safetyNote = "High daytime foot traffic near transit and municipal offices.",
                latitude = baseLat - 0.003,
                longitude = baseLon + 0.004
            ),
            SafeMeetupZone(
                id = "safe_station_${areaLabel.lowercase(Locale.US).replace(Regex("[^a-z0-9]+"), "_")}",
                name = "$areaLabel Central Station Concourse",
                zoneType = "Transit Hub & Security Desk",
                areaLabel = areaLabel,
                safetyNote = "Easy rail/bus access with public seating and power outlets for device testing.",
                latitude = baseLat + 0.002,
                longitude = baseLon - 0.004
            ),
            SafeMeetupZone(
                id = "safe_library_${areaLabel.lowercase(Locale.US).replace(Regex("[^a-z0-9]+"), "_")}",
                name = "$areaLabel Public Library Atrium",
                zoneType = "Quiet Indoor Community Hub",
                areaLabel = areaLabel,
                safetyNote = "Indoor lobby ideal for inspecting electronics, books, and smaller items.",
                latitude = baseLat - 0.004,
                longitude = baseLon - 0.002
            ),
            SafeMeetupZone(
                id = "safe_campus_${areaLabel.lowercase(Locale.US).replace(Regex("[^a-z0-9]+"), "_")}",
                name = "$areaLabel University Union / Campus Security Desk",
                zoneType = "Staffed Campus Safe Zone",
                areaLabel = areaLabel,
                safetyNote = "High student foot traffic with staffed desk — ideal for textbooks, calculators, and dorm gear.",
                latitude = baseLat + 0.005,
                longitude = baseLon - 0.003
            )
        )
    }
}
