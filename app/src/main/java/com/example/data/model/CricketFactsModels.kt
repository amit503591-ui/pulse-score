package com.example.data.model

import androidx.compose.runtime.Immutable

enum class CricketFactCategory(val label: String) {
    ALL("All Facts"),
    RECORDS("World Records"),
    FIRSTS("Historic Firsts"),
    TOURNAMENTS("World Cups & IPL"),
    RULES("Laws & Pitch")
}

@Immutable
data class CricketFactEntry(
    val id: String,
    val category: CricketFactCategory,
    val title: String,
    val highlightValue: String,
    val detail: String,
    val sourceLabel: String,
    val wikiArticleTitle: String
)

object CricketFactsCatalog {
    val facts: List<CricketFactEntry> = listOf(
        CricketFactEntry(
            id = "cf_first_test",
            category = CricketFactCategory.FIRSTS,
            title = "First Official Test Match Ever Played",
            highlightValue = "March 15, 1877 • MCG",
            detail = "Australia defeated England by 45 runs at the Melbourne Cricket Ground in the very first recognized Test match. Charles Bannerman scored the inaugural Test century (165*).",
            sourceLabel = "ICC & Wisden Archive",
            wikiArticleTitle = "1876–77 English cricket season"
        ),
        CricketFactEntry(
            id = "cf_first_odi",
            category = CricketFactCategory.FIRSTS,
            title = "How One-Day International (ODI) Cricket Was Born",
            highlightValue = "January 5, 1971 • MCG",
            detail = "After three days of rain washed out the Melbourne Test between Australia and England, officials scheduled a 40-over-a-side match—accidentally inventing ODI cricket.",
            sourceLabel = "ESPNcricinfo / MCC",
            wikiArticleTitle = "One Day International"
        ),
        CricketFactEntry(
            id = "cf_first_t20i",
            category = CricketFactCategory.FIRSTS,
            title = "First Men's & Women's T20 Internationals",
            highlightValue = "2004 (Women) • 2005 (Men)",
            detail = "England Women vs New Zealand Women played the first T20I in August 2004 at Hove, followed by Australia vs New Zealand Men in February 2005 at Eden Park.",
            sourceLabel = "ICC Historical Records",
            wikiArticleTitle = "Twenty20 International"
        ),
        CricketFactEntry(
            id = "cf_sachin_100",
            category = CricketFactCategory.RECORDS,
            title = "Most International Centuries & Runs",
            highlightValue = "100 Centuries • 34,357 Runs",
            detail = "Sachin Tendulkar holds the all-time international cricket records for 100 centuries (51 Test, 49 ODI) and 34,357 international runs across a 24-year career.",
            sourceLabel = "ICC Official Stats",
            wikiArticleTitle = "Sachin Tendulkar"
        ),
        CricketFactEntry(
            id = "cf_bradman_avg",
            category = CricketFactCategory.RECORDS,
            title = "Highest Test Batting Average of All Time",
            highlightValue = "99.94 • Sir Donald Bradman",
            detail = "Australia's Don Bradman finished with a Test average of 99.94 across 52 Tests—needing just 4 runs in his final innings at The Oval in 1948 to average 100.00.",
            sourceLabel = "Wisden / Wikipedia",
            wikiArticleTitle = "Don Bradman"
        ),
        CricketFactEntry(
            id = "cf_rohit_264",
            category = CricketFactCategory.RECORDS,
            title = "Highest Individual Score in ODI Cricket",
            highlightValue = "264 Runs • Rohit Sharma",
            detail = "India's Rohit Sharma smashed 264 off 173 balls (33 fours, 9 sixes) against Sri Lanka at Eden Gardens in 2014—and is the only batter with three ODI double centuries.",
            sourceLabel = "ESPNcricinfo Records",
            wikiArticleTitle = "Rohit Sharma"
        ),
        CricketFactEntry(
            id = "cf_lara_400",
            category = CricketFactCategory.RECORDS,
            title = "Highest Individual Test & First-Class Scores",
            highlightValue = "400* (Test) • 501* (FC)",
            detail = "West Indies legend Brian Lara holds both the highest Test score (400 not out vs England in 2004) and the highest First-Class score (501 not out for Warwickshire in 1994).",
            sourceLabel = "ICC & Wisden Archive",
            wikiArticleTitle = "Brian Lara"
        ),
        CricketFactEntry(
            id = "cf_murali_800",
            category = CricketFactCategory.RECORDS,
            title = "Most International & Test Wickets",
            highlightValue = "800 Test • 1,347 Int'l Wickets",
            detail = "Sri Lanka's Muttiah Muralitharan claimed 800 Test wickets and 534 ODI wickets (1,347 total), taking his 800th Test scalp on the very last ball of his Test career.",
            sourceLabel = "ICC Official Stats",
            wikiArticleTitle = "Muttiah Muralitharan"
        ),
        CricketFactEntry(
            id = "cf_kohli_50_odi",
            category = CricketFactCategory.RECORDS,
            title = "Most ODI Centuries in Cricket History",
            highlightValue = "50+ ODI Centuries • Virat Kohli",
            detail = "Virat Kohli broke the long-standing record of 49 ODI centuries during the 2023 World Cup semi-final at Wankhede Stadium, Mumbai.",
            sourceLabel = "ICC Official Stats",
            wikiArticleTitle = "Virat Kohli"
        ),
        CricketFactEntry(
            id = "cf_laker_19",
            category = CricketFactCategory.RECORDS,
            title = "Most Wickets in a Single Test Match",
            highlightValue = "19 for 90 • Jim Laker (1956)",
            detail = "England off-spinner Jim Laker took 9/37 in the first innings and 10/53 in the second innings vs Australia at Old Trafford—19 out of 20 possible wickets.",
            sourceLabel = "Wisden Archive",
            wikiArticleTitle = "Jim Laker"
        ),
        CricketFactEntry(
            id = "cf_olympics_return",
            category = CricketFactCategory.TOURNAMENTS,
            title = "Cricket Returns to the Olympics After 128 Years",
            highlightValue = "LA 2028 • Last Played 1900",
            detail = "Before Los Angeles 2028 T20 Cricket, cricket appeared at the Olympics only once—at Paris 1900 where Great Britain beat France in a single 2-day match.",
            sourceLabel = "IOC & ICC",
            wikiArticleTitle = "Cricket at the Summer Olympics"
        ),
        CricketFactEntry(
            id = "cf_ashes_urn",
            category = CricketFactCategory.TOURNAMENTS,
            title = "The Tiny 10.5 cm Ashes Urn Tradition",
            highlightValue = "Since 1882 • Lord's Museum",
            detail = "After Australia's first win on English soil in 1882, a mock obituary mourned 'English cricket's ashes.' The original 10.5 cm terracotta urn stays at Lord's; winners lift a Waterford crystal replica.",
            sourceLabel = "MCC / Lord's Archive",
            wikiArticleTitle = "The Ashes"
        ),
        CricketFactEntry(
            id = "cf_ipl_launch",
            category = CricketFactCategory.TOURNAMENTS,
            title = "Inaugural IPL Match Fireworks",
            highlightValue = "April 18, 2008 • 158* by McCullum",
            detail = "Brendon McCullum lit up the very first IPL match for Kolkata Knight Riders with 158* off 73 balls vs RCB in Bengaluru, launching the world's biggest T20 league.",
            sourceLabel = "IPL / ESPNcricinfo",
            wikiArticleTitle = "Indian Premier League"
        ),
        CricketFactEntry(
            id = "cf_pitch_22_yards",
            category = CricketFactCategory.RULES,
            title = "Why a Cricket Pitch Is Exactly 22 Yards",
            highlightValue = "22 Yards (20.12 m) = 1 Chain",
            detail = "The pitch length between wickets comes from the historical English land-surveying unit called a 'chain' (66 feet / 22 yards), unchanged since the 1744 Laws of Cricket.",
            sourceLabel = "MCC Laws of Cricket",
            wikiArticleTitle = "Cricket pitch"
        ),
        CricketFactEntry(
            id = "cf_10_dismissals",
            category = CricketFactCategory.RULES,
            title = "10 Official Ways to Get Out in Cricket",
            highlightValue = "Bowled to Timed Out",
            detail = "The MCC Laws list 10 dismissals: Bowled, Caught, LBW, Run Out, Stumped, Hit Wicket, Hit the Ball Twice, Obstructing the Field, Timed Out, and Retired Out.",
            sourceLabel = "MCC Laws of Cricket",
            wikiArticleTitle = "Dismissal (cricket)"
        ),
        CricketFactEntry(
            id = "cf_dls_method",
            category = CricketFactCategory.RULES,
            title = "How the DLS Rain Rule Calculates Targets",
            highlightValue = "Overs + Wickets Resource Curve",
            detail = "The Duckworth-Lewis-Stern method measures batting 'resources' remaining as a mathematical curve of both overs left and wickets in hand, ensuring fair rain-shortened chases.",
            sourceLabel = "ICC Playing Conditions",
            wikiArticleTitle = "Duckworth–Lewis–Stern method"
        )
    )
}
