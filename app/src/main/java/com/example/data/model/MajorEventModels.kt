package com.example.data.model

import androidx.compose.runtime.Immutable

@Immutable
data class MajorSportsEvent(
    val id: String,
    val title: String,
    val sport: String,
    val category: SportCategory,
    val editionNumber: String,
    val hostLocation: String,
    val datesLabel: String,
    val teamsScale: String,
    val defendingChampion: String,
    val mostSuccessful: String,
    val firstEdition: String,
    val wikiArticleTitle: String,
    val keyFacts: List<ImportantFact>
)

@Immutable
data class MajorEventDetail(
    val event: MajorSportsEvent,
    val liveOverview: String,
    val heroImageUrl: String?,
    val wikiUrl: String?
)

object MajorEventsCatalog {
    val events: List<MajorSportsEvent> = listOf(
        MajorSportsEvent(
            id = "fifa_wc_2026",
            title = "FIFA World Cup 2026",
            sport = "Football",
            category = SportCategory.SOCCER,
            editionNumber = "23rd FIFA World Cup",
            hostLocation = "USA, Canada & Mexico (16 Host Cities)",
            datesLabel = "June 11 – July 19, 2026",
            teamsScale = "48 National Teams • 104 Matches",
            defendingChampion = "Argentina (2022)",
            mostSuccessful = "Brazil (5 Titles)",
            firstEdition = "1930 in Uruguay",
            wikiArticleTitle = "2026 FIFA World Cup",
            keyFacts = listOf(
                ImportantFact("Edition Number Till Now", "23rd FIFA World Cup", "Held every 4 years since the inaugural 1930 tournament in Uruguay."),
                ImportantFact("Where It Is Held", "United States, Canada & Mexico", "First World Cup co-hosted by 3 nations across 16 cities, with the final at MetLife Stadium (New York/New Jersey)."),
                ImportantFact("Expanded Format", "48 Teams • 104 Matches", "Expanded from 32 to 48 nations for the first time in history, featuring a Round of 32 knockout stage."),
                ImportantFact("Record & Defending Champions", "Brazil (5×) • Argentina (Defending)", "Brazil leads all nations with 5 titles; Germany & Italy have 4 each; Argentina won the 22nd edition in Qatar 2022."),
                ImportantFact("Historic Host Record", "Mexico's 3rd Time Hosting", "Mexico becomes the first country ever to host or co-host three men's FIFA World Cups (1970, 1986, 2026).")
            )
        ),
        MajorSportsEvent(
            id = "icc_cwc_2027",
            title = "ICC Men's Cricket World Cup 2027",
            sport = "Cricket",
            category = SportCategory.CRICKET,
            editionNumber = "14th ODI World Cup",
            hostLocation = "South Africa, Zimbabwe & Namibia",
            datesLabel = "October – November 2027",
            teamsScale = "14 National Teams • 54 Matches",
            defendingChampion = "Australia (2023)",
            mostSuccessful = "Australia (6 Titles)",
            firstEdition = "1975 in England",
            wikiArticleTitle = "2027 Cricket World Cup",
            keyFacts = listOf(
                ImportantFact("Edition Number Till Now", "14th ICC Men's Cricket World Cup", "Cricket's flagship 50-over ODI World Cup first began in 1975 in England."),
                ImportantFact("Where It Is Held", "South Africa, Zimbabwe & Namibia", "Returns to Southern Africa for the first time since 2003, with Namibia co-hosting for the first time."),
                ImportantFact("Tournament Format", "14 Teams • Super Six Stage", "Two groups of 7 teams advance to a Super Six stage, followed by semi-finals and the final."),
                ImportantFact("Champions History", "Australia (6×) • India & West Indies (2×)", "Australia is the defending 2023 champion and most decorated team in ODI World Cup history.")
            )
        ),
        MajorSportsEvent(
            id = "ipl_2027",
            title = "IPL 2027 (Indian Premier League)",
            sport = "Cricket",
            category = SportCategory.CRICKET,
            editionNumber = "20th IPL Edition",
            hostLocation = "India (10 Franchise Home Venues)",
            datesLabel = "March – May 2027",
            teamsScale = "10 Franchises • 74+ Matches",
            defendingChampion = "Defending IPL Holders",
            mostSuccessful = "Mumbai Indians & Chennai Super Kings (5 Titles Each)",
            firstEdition = "2008 (Won by Rajasthan Royals)",
            wikiArticleTitle = "Indian Premier League",
            keyFacts = listOf(
                ImportantFact("Edition Number Till Now", "20th Season of IPL", "Marks two decades of the world's most watched T20 cricket league since its 2008 launch."),
                ImportantFact("Where It Is Held", "Across India's Iconic Stadiums", "Hosted in Mumbai (Wankhede), Chennai (Chepauk), Bengaluru, Kolkata (Eden Gardens), Ahmedabad (Narendra Modi Stadium) and more."),
                ImportantFact("Most Successful Franchises", "MI (5×) & CSK (5×)", "Mumbai Indians and Chennai Super Kings share the record for most IPL championships, followed by KKR (3×)."),
                ImportantFact("Global Cricket Impact", "World's Biggest T20 League", "Features top international and Indian stars competing in a double round-robin plus 4-match Playoff format.")
            )
        ),
        MajorSportsEvent(
            id = "la_2028_olympics",
            title = "Los Angeles 2028 Summer Olympics",
            sport = "Multi-Sport",
            category = SportCategory.ALL,
            editionNumber = "34th Summer Olympics (XXXIV)",
            hostLocation = "Los Angeles, California, USA",
            datesLabel = "July 14 – July 30, 2028",
            teamsScale = "200+ Nations • 10,500+ Athletes",
            defendingChampion = "USA (2024 Medal Table Leader)",
            mostSuccessful = "United States (All-Time Summer Medals)",
            firstEdition = "1896 in Athens, Greece",
            wikiArticleTitle = "2028 Summer Olympics",
            keyFacts = listOf(
                ImportantFact("Edition Number Till Now", "Games of the XXXIV Olympiad (34th)", "Modern Summer Olympic Games began in Athens in 1896."),
                ImportantFact("Where It Is Held", "Los Angeles, California, USA", "Joins London and Paris as the only cities to host the Summer Olympics three times (1932, 1984, 2028)."),
                ImportantFact("Cricket Returns to Olympics!", "T20 Cricket Back After 128 Years", "Cricket returns to the Olympics for the first time since 1900, alongside Flag Football, Squash, Lacrosse & Baseball/Softball."),
                ImportantFact("Iconic Venues", "LA Memorial Coliseum & SoFi Stadium", "Uses existing world-class venues across Southern California with zero permanent new stadium construction.")
            )
        ),
        MajorSportsEvent(
            id = "fifa_wc_2030",
            title = "FIFA World Cup 2030 (Centenary)",
            sport = "Football",
            category = SportCategory.SOCCER,
            editionNumber = "24th FIFA World Cup (100th Year)",
            hostLocation = "Spain, Portugal & Morocco (+ South America)",
            datesLabel = "June – July 2030",
            teamsScale = "48 National Teams • 6 Host Nations",
            defendingChampion = "TBD (2026 Winner)",
            mostSuccessful = "Brazil (5 Titles)",
            firstEdition = "1930 in Uruguay",
            wikiArticleTitle = "2030 FIFA World Cup",
            keyFacts = listOf(
                ImportantFact("Edition Number Till Now", "24th FIFA World Cup • 100-Year Centenary", "Celebrates 100 years since the very first FIFA World Cup held in Montevideo, Uruguay in 1930."),
                ImportantFact("Where It Is Held", "3 Continents • 6 Countries", "Main hosts are Spain, Portugal & Morocco, with 3 centenary celebration opening matches in Uruguay, Argentina & Paraguay."),
                ImportantFact("Historic Milestone", "First 3-Continent World Cup", "First World Cup spanning Europe, Africa, and South America in football history.")
            )
        ),
        MajorSportsEvent(
            id = "uefa_euro_2028",
            title = "UEFA Euro 2028",
            sport = "Football",
            category = SportCategory.SOCCER,
            editionNumber = "18th UEFA European Championship",
            hostLocation = "United Kingdom & Republic of Ireland",
            datesLabel = "June – July 2028",
            teamsScale = "24 European Nations • 51 Matches",
            defendingChampion = "Spain (2024)",
            mostSuccessful = "Spain (4 Titles)",
            firstEdition = "1960 in France",
            wikiArticleTitle = "UEFA Euro 2028",
            keyFacts = listOf(
                ImportantFact("Edition Number Till Now", "18th UEFA Euro Championship", "Europe's premier quadrennial international football tournament since 1960."),
                ImportantFact("Where It Is Held", "England, Scotland, Wales, Northern Ireland & Ireland", "Hosted across 9 iconic stadiums including Wembley, Tottenham Hotspur Stadium, Hampden Park & Aviva Stadium."),
                ImportantFact("Record Champions", "Spain (4×) • Germany (3×)", "Spain became the first nation to win 4 European Championships in 2024.")
            )
        ),
        MajorSportsEvent(
            id = "super_bowl_lxi",
            title = "Super Bowl LXI (2027)",
            sport = "American Football",
            category = SportCategory.AMERICAN_FOOTBALL,
            editionNumber = "61st Super Bowl (LXI)",
            hostLocation = "SoFi Stadium, Inglewood, California",
            datesLabel = "February 14, 2027",
            teamsScale = "AFC vs NFC Champion",
            defendingChampion = "NFL Defending Champions",
            mostSuccessful = "New England Patriots & Pittsburgh Steelers (6 Each)",
            firstEdition = "1967 (Super Bowl I)",
            wikiArticleTitle = "Super Bowl LXI",
            keyFacts = listOf(
                ImportantFact("Edition Number Till Now", "61st NFL Championship Super Bowl", "Crowning the NFL season champion since Super Bowl I in January 1967."),
                ImportantFact("Where It Is Held", "SoFi Stadium, Greater Los Angeles", "Second Super Bowl hosted at SoFi Stadium (previously Super Bowl LVI in 2022) and 9th in the Los Angeles area."),
                ImportantFact("All-Time Franchise Leaders", "Patriots (6) & Steelers (6)", "Followed closely by the Dallas Cowboys (5), San Francisco 49ers (5), and Kansas City Chiefs (4).")
            )
        ),
        MajorSportsEvent(
            id = "rugby_wc_2027",
            title = "Men's Rugby World Cup 2027",
            sport = "Rugby",
            category = SportCategory.RUGBY,
            editionNumber = "11th Rugby World Cup",
            hostLocation = "Australia (7 Host Cities)",
            datesLabel = "October 1 – November 13, 2027",
            teamsScale = "24 National Teams (Expanded)",
            defendingChampion = "South Africa (2023)",
            mostSuccessful = "South Africa (4 Titles)",
            firstEdition = "1987 in Australia & New Zealand",
            wikiArticleTitle = "2027 Men's Rugby World Cup",
            keyFacts = listOf(
                ImportantFact("Edition Number Till Now", "11th Men's Rugby World Cup", "Held every 4 years since the inaugural 1987 championship."),
                ImportantFact("Where It Is Held", "Australia", "Matches staged across Sydney, Melbourne, Brisbane, Perth, Adelaide, Newcastle & Townsville."),
                ImportantFact("Expanded Format", "24 Teams & Round of 16", "Expanded from 20 to 24 teams for the first time in Rugby World Cup history."),
                ImportantFact("Webb Ellis Cup Leaders", "South Africa (4×) • New Zealand (3×)", "South Africa enters as back-to-back defending champions (2019 & 2023).")
            )
        ),
        MajorSportsEvent(
            id = "wimbledon_2027",
            title = "Wimbledon Championships 2027",
            sport = "Tennis",
            category = SportCategory.TENNIS,
            editionNumber = "140th Wimbledon Championships",
            hostLocation = "All England Club, London, UK",
            datesLabel = "June – July 2027",
            teamsScale = "128 Singles Draw (Men & Women)",
            defendingChampion = "Defending Grass-Court Champions",
            mostSuccessful = "Roger Federer (8 Men's) • Martina Navratilova (9 Women's)",
            firstEdition = "1877 in London",
            wikiArticleTitle = "The Championships, Wimbledon",
            keyFacts = listOf(
                ImportantFact("Edition Number Till Now", "140th Edition • Oldest Tennis Major", "First played in 1877, making Wimbledon the oldest tennis tournament in the world."),
                ImportantFact("Where It Is Held", "All England Lawn Tennis Club, SW19 London", "The only Grand Slam still played on traditional outdoor grass courts."),
                ImportantFact("Iconic Traditions", "All-White Dress Code & Centre Court", "Famous for strict all-white player attire, Royal Box, and strawberries & cream.")
            )
        ),
        MajorSportsEvent(
            id = "icc_t20_wc_2028",
            title = "ICC Men's T20 World Cup 2028",
            sport = "Cricket",
            category = SportCategory.CRICKET,
            editionNumber = "11th ICC T20 World Cup",
            hostLocation = "Australia & New Zealand",
            datesLabel = "October – November 2028",
            teamsScale = "20 National Teams • 55 Matches",
            defendingChampion = "Defending T20 World Cup Holders",
            mostSuccessful = "India, England & West Indies (2+ Titles)",
            firstEdition = "2007 in South Africa",
            wikiArticleTitle = "2028 Men's T20 World Cup",
            keyFacts = listOf(
                ImportantFact("Edition Number Till Now", "11th ICC Men's T20 World Cup", "Played biennially since India won the inaugural 2007 edition in South Africa."),
                ImportantFact("Where It Is Held", "Australia & New Zealand", "Co-hosted across iconic venues like MCG, SCG, Eden Park & Basin Reserve."),
                ImportantFact("Global Cricket Showcase", "20 Teams Across 4 Groups", "Maintains the exciting 20-nation global T20 format featuring associate and full-member nations.")
            )
        )
    )
}
