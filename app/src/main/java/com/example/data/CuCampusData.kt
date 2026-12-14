package com.example.data

enum class TransitType(val label: String) {
    SHUTTLE_TRAIN("Shuttle Train"),
    CAMPUS_BUS("Campus Bus")
}

enum class TransitDirection(val label: String) {
    TO_CAMPUS("City -> CU Campus"),
    TO_CITY("CU Campus -> City")
}

data class TransitScheduleItem(
    val id: String,
    val type: TransitType,
    val direction: TransitDirection,
    val departureMinutes: Int, // Minutes since midnight
    val routeTitle: String,
    val origin: String,
    val destination: String,
    val stops: List<String>,
    val durationMinutes: Int,
    val note: String
)

data class BuiltInQuizQuestion(
    val id: String,
    val subject: String,
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String
)

object CuCampusData {

    val departments = listOf(
        "Computer Science & Engineering",
        "Electrical & Electronic Engineering",
        "Economics",
        "Business Administration (BBA)",
        "English",
        "Law",
        "Physics",
        "Chemistry",
        "Marine Sciences & Fisheries",
        "Political Science"
    )

    val residentialHalls = listOf(
        "Non-Resident (Shuttle Commuter)",
        "Shah Amanat Hall",
        "Shaheed Abdur Rab Hall",
        "Suhrawardy Hall",
        "Alaol Hall",
        "A. F. Rahman Hall",
        "Pritilata Hall",
        "Deshnetri Begum Khaleda Zia Hall",
        "Shamsun Nahar Hall",
        "Masterda Surja Sen Hall",
        "Bangabandhu Sheikh Mujibur Rahman Hall"
    )

    val shuttleSchedules: List<TransitScheduleItem> = listOf(
        // Shuttle Train: City (Chattogram Station / Sholoshohor) -> CU Campus
        TransitScheduleItem(
            id = "train_campus_0715",
            type = TransitType.SHUTTLE_TRAIN,
            direction = TransitDirection.TO_CAMPUS,
            departureMinutes = 7 * 60 + 15,
            routeTitle = "Morning Shuttle 1",
            origin = "Chattogram Station",
            destination = "CU Station",
            stops = listOf("Bottole", "Jhautola", "Sholoshohor", "Cantonment", "Fatehabad", "CU Station"),
            durationMinutes = 55,
            note = "Starts from Chattogram Railway Station (Bottole)"
        ),
        TransitScheduleItem(
            id = "train_campus_0740",
            type = TransitType.SHUTTLE_TRAIN,
            direction = TransitDirection.TO_CAMPUS,
            departureMinutes = 7 * 60 + 40,
            routeTitle = "Morning Shuttle 2",
            origin = "Chattogram Station",
            destination = "CU Station",
            stops = listOf("Bottole", "Jhautola", "Sholoshohor", "Cantonment", "Fatehabad", "CU Station"),
            durationMinutes = 55,
            note = "Popular trip for 9:00 AM lectures"
        ),
        TransitScheduleItem(
            id = "train_campus_0930",
            type = TransitType.SHUTTLE_TRAIN,
            direction = TransitDirection.TO_CAMPUS,
            departureMinutes = 9 * 60 + 30,
            routeTitle = "Mid-Morning Sholoshohor Shuttle",
            origin = "Sholoshohor Junction",
            destination = "CU Station",
            stops = listOf("Sholoshohor", "Cantonment", "Fatehabad", "CU Station"),
            durationMinutes = 40,
            note = "Departs from Sholoshohor Platform 2"
        ),
        TransitScheduleItem(
            id = "train_campus_1015",
            type = TransitType.SHUTTLE_TRAIN,
            direction = TransitDirection.TO_CAMPUS,
            departureMinutes = 10 * 60 + 15,
            routeTitle = "Late-Morning Shuttle",
            origin = "Sholoshohor Junction",
            destination = "CU Station",
            stops = listOf("Sholoshohor", "Cantonment", "Fatehabad", "CU Station"),
            durationMinutes = 40,
            note = "Ideal for 11:30 AM labs & seminars"
        ),
        TransitScheduleItem(
            id = "train_campus_1130",
            type = TransitType.SHUTTLE_TRAIN,
            direction = TransitDirection.TO_CAMPUS,
            departureMinutes = 11 * 60 + 30,
            routeTitle = "Noon Shuttle",
            origin = "Sholoshohor Junction",
            destination = "CU Station",
            stops = listOf("Sholoshohor", "Cantonment", "Fatehabad", "CU Station"),
            durationMinutes = 40,
            note = "Direct connection to Zero Point"
        ),
        TransitScheduleItem(
            id = "train_campus_1450",
            type = TransitType.SHUTTLE_TRAIN,
            direction = TransitDirection.TO_CAMPUS,
            departureMinutes = 14 * 60 + 50,
            routeTitle = "Afternoon Shuttle",
            origin = "Chattogram Station",
            destination = "CU Station",
            stops = listOf("Bottole", "Sholoshohor", "Cantonment", "Fatehabad", "CU Station"),
            durationMinutes = 55,
            note = "Afternoon library & hall return trip"
        ),
        TransitScheduleItem(
            id = "train_campus_1550",
            type = TransitType.SHUTTLE_TRAIN,
            direction = TransitDirection.TO_CAMPUS,
            departureMinutes = 15 * 60 + 50,
            routeTitle = "Evening Shuttle 1",
            origin = "Chattogram Station",
            destination = "CU Station",
            stops = listOf("Bottole", "Sholoshohor", "Cantonment", "Fatehabad", "CU Station"),
            durationMinutes = 55,
            note = "Evening session & residential hall commuters"
        ),
        TransitScheduleItem(
            id = "train_campus_2030",
            type = TransitType.SHUTTLE_TRAIN,
            direction = TransitDirection.TO_CAMPUS,
            departureMinutes = 20 * 60 + 30,
            routeTitle = "Night Shuttle",
            origin = "Chattogram Station",
            destination = "CU Station",
            stops = listOf("Bottole", "Sholoshohor", "Cantonment", "Fatehabad", "CU Station"),
            durationMinutes = 50,
            note = "Final night train to campus"
        ),

        // Shuttle Train: CU Campus -> City
        TransitScheduleItem(
            id = "train_city_0845",
            type = TransitType.SHUTTLE_TRAIN,
            direction = TransitDirection.TO_CITY,
            departureMinutes = 8 * 60 + 45,
            routeTitle = "Morning Return 1",
            origin = "CU Station",
            destination = "Sholoshohor",
            stops = listOf("CU Station", "Fatehabad", "Cantonment", "Sholoshohor"),
            durationMinutes = 40,
            note = "Morning city-bound shuttle"
        ),
        TransitScheduleItem(
            id = "train_city_1035",
            type = TransitType.SHUTTLE_TRAIN,
            direction = TransitDirection.TO_CITY,
            departureMinutes = 10 * 60 + 35,
            routeTitle = "Mid-Day Return",
            origin = "CU Station",
            destination = "Sholoshohor",
            stops = listOf("CU Station", "Fatehabad", "Cantonment", "Sholoshohor"),
            durationMinutes = 40,
            note = "After early morning classes"
        ),
        TransitScheduleItem(
            id = "train_city_1330",
            type = TransitType.SHUTTLE_TRAIN,
            direction = TransitDirection.TO_CITY,
            departureMinutes = 13 * 60 + 30,
            routeTitle = "Lunch Hour Return",
            origin = "CU Station",
            destination = "Chattogram Station",
            stops = listOf("CU Station", "Fatehabad", "Cantonment", "Sholoshohor", "Bottole"),
            durationMinutes = 55,
            note = "Goes all the way to Bottole Station"
        ),
        TransitScheduleItem(
            id = "train_city_1430",
            type = TransitType.SHUTTLE_TRAIN,
            direction = TransitDirection.TO_CITY,
            departureMinutes = 14 * 60 + 30,
            routeTitle = "Afternoon Return",
            origin = "CU Station",
            destination = "Chattogram Station",
            stops = listOf("CU Station", "Fatehabad", "Cantonment", "Sholoshohor", "Bottole"),
            durationMinutes = 55,
            note = "Peak afternoon commuter train"
        ),
        TransitScheduleItem(
            id = "train_city_1600",
            type = TransitType.SHUTTLE_TRAIN,
            direction = TransitDirection.TO_CITY,
            departureMinutes = 16 * 60,
            routeTitle = "4 PM Express Return",
            origin = "CU Station",
            destination = "Chattogram Station",
            stops = listOf("CU Station", "Fatehabad", "Cantonment", "Sholoshohor", "Bottole"),
            durationMinutes = 55,
            note = "Busiest post-lab departure"
        ),
        TransitScheduleItem(
            id = "train_city_1730",
            type = TransitType.SHUTTLE_TRAIN,
            direction = TransitDirection.TO_CITY,
            departureMinutes = 17 * 60 + 30,
            routeTitle = "Evening Return",
            origin = "CU Station",
            destination = "Chattogram Station",
            stops = listOf("CU Station", "Fatehabad", "Cantonment", "Sholoshohor", "Bottole"),
            durationMinutes = 55,
            note = "Sunset hill campus return"
        ),
        TransitScheduleItem(
            id = "train_city_2130",
            type = TransitType.SHUTTLE_TRAIN,
            direction = TransitDirection.TO_CITY,
            departureMinutes = 21 * 60 + 30,
            routeTitle = "Last Night Return",
            origin = "CU Station",
            destination = "Chattogram Station",
            stops = listOf("CU Station", "Fatehabad", "Cantonment", "Sholoshohor", "Bottole"),
            durationMinutes = 50,
            note = "Final city-bound shuttle after evening library"
        ),

        // Campus Buses
        TransitScheduleItem(
            id = "bus_campus_0810",
            type = TransitType.CAMPUS_BUS,
            direction = TransitDirection.TO_CAMPUS,
            departureMinutes = 8 * 60 + 10,
            routeTitle = "GEC - Oxygen - Zero Point Bus",
            origin = "GEC Circle",
            destination = "CU Zero Point",
            stops = listOf("GEC Circle", "2 No. Gate", "Muradpur", "Oxygen", "1 No. Gate", "Zero Point"),
            durationMinutes = 45,
            note = "University student bus along Hathazari Rd"
        ),
        TransitScheduleItem(
            id = "bus_internal_0915",
            type = TransitType.CAMPUS_BUS,
            direction = TransitDirection.TO_CAMPUS,
            departureMinutes = 9 * 60 + 15,
            routeTitle = "Circular Faculty Loop",
            origin = "CU Station",
            destination = "IT & Science Faculty",
            stops = listOf("CU Station", "Zero Point", "BBA Faculty", "Arts & Humanities", "Science Faculty", "IT Building"),
            durationMinutes = 15,
            note = "Connects morning shuttle arrivals to upper hills"
        ),
        TransitScheduleItem(
            id = "bus_city_1345",
            type = TransitType.CAMPUS_BUS,
            direction = TransitDirection.TO_CITY,
            departureMinutes = 13 * 60 + 45,
            routeTitle = "Zero Point - New Market Bus",
            origin = "CU Zero Point",
            destination = "New Market",
            stops = listOf("Zero Point", "1 No. Gate", "Oxygen", "Muradpur", "Chawkbazar", "New Market"),
            durationMinutes = 50,
            note = "Mid-day city bus"
        ),
        TransitScheduleItem(
            id = "bus_city_1615",
            type = TransitType.CAMPUS_BUS,
            direction = TransitDirection.TO_CITY,
            departureMinutes = 16 * 60 + 15,
            routeTitle = "Zero Point - Bahaddarhat - Agrabad",
            origin = "CU Zero Point",
            destination = "Agrabad",
            stops = listOf("Zero Point", "Oxygen", "Muradpur", "Bahaddarhat", "GEC", "Agrabad"),
            durationMinutes = 60,
            note = "Afternoon student bus"
        )
    )

    val builtInQuizzes: List<BuiltInQuizQuestion> = listOf(
        BuiltInQuizQuestion(
            id = "quiz_cse_1",
            subject = "Algorithms & Data Structures",
            question = "What is the worst-case time complexity of Merge Sort on an array of n elements?",
            options = listOf("O(n)", "O(n log n)", "O(n^2)", "O(log n)"),
            correctIndex = 1,
            explanation = "Merge Sort always divides the array in half and merges in linear time: T(n) = 2T(n/2) + O(n) = O(n log n)."
        ),
        BuiltInQuizQuestion(
            id = "quiz_cse_2",
            subject = "Algorithms & Data Structures",
            question = "Which data structure is primarily used to implement Breadth-First Search (BFS) on a graph?",
            options = listOf("Stack", "Priority Queue", "Queue (FIFO)", "Disjoint Set"),
            correctIndex = 2,
            explanation = "BFS explores vertices level by level using a FIFO Queue."
        ),
        BuiltInQuizQuestion(
            id = "quiz_cse_3",
            subject = "Algorithms & Data Structures",
            question = "In a balanced Binary Search Tree (AVL), what is the maximum allowed height difference between left and right subtrees?",
            options = listOf("0", "1", "2", "log n"),
            correctIndex = 1,
            explanation = "An AVL tree enforces a balance factor of -1, 0, or +1 at every node."
        ),
        BuiltInQuizQuestion(
            id = "quiz_cu_1",
            subject = "CU Campus & Heritage",
            question = "In which year was the University of Chittagong officially inaugurated?",
            options = listOf("1958", "1966", "1971", "1974"),
            correctIndex = 1,
            explanation = "The University of Chittagong was inaugurated on November 18, 1966, located in Fatehpur, Hathazari."
        ),
        BuiltInQuizQuestion(
            id = "quiz_cu_2",
            subject = "CU Campus & Heritage",
            question = "What is the iconic rail service connecting Chattogram City to the University of Chittagong campus?",
            options = listOf("Hill Express", "CU Shuttle Train", "Karnaphuli Local", "Subarna Commuter"),
            correctIndex = 1,
            explanation = "The CU Shuttle Train is iconic to student life at Chittagong University, running daily between Chattogram Station/Sholoshohor and CU Station."
        ),
        BuiltInQuizQuestion(
            id = "quiz_cu_3",
            subject = "CU Campus & Heritage",
            question = "Which sculptural monument stands prominently near the Central Library / administrative heart of CU?",
            options = listOf("Smriti Chironton", "Aparajeyo Bangla", "Shabash Bangladesh", "Raju Memorial"),
            correctIndex = 0,
            explanation = "Smriti Chironton and the Shaheed Minar / Buddhijibi Smritishoudho honor martyrs on the scenic CU campus."
        ),
        BuiltInQuizQuestion(
            id = "quiz_bba_1",
            subject = "Economics & Management",
            question = "In microeconomics, what happens when marginal cost (MC) is below average total cost (ATC)?",
            options = listOf("ATC is rising", "ATC is falling", "ATC is at maximum", "Profit is zero"),
            correctIndex = 1,
            explanation = "Whenever marginal cost is below average total cost, producing one more unit pulls the average down."
        ),
        BuiltInQuizQuestion(
            id = "quiz_bba_2",
            subject = "Economics & Management",
            question = "Which financial statement reports a company's revenues and expenses over a specific period?",
            options = listOf("Balance Sheet", "Income Statement", "Cash Flow Statement", "Trial Balance"),
            correctIndex = 1,
            explanation = "The Income Statement (Profit & Loss Statement) summarizes revenues and expenses across an accounting period."
        ),
        BuiltInQuizQuestion(
            id = "quiz_eng_1",
            subject = "Academic Writing & Logic",
            question = "Which logical fallacy occurs when an argument attacks the person rather than their claim?",
            options = listOf("Straw Man", "Ad Hominem", "Slippery Slope", "False Dilemma"),
            correctIndex = 1,
            explanation = "Ad Hominem directs criticism at the speaker's character instead of addressing the argument itself."
        )
    )

    fun starterRoutinePayloads(userId: String): List<RoutineItem> = listOf(
        RoutineItem(
            userId = userId,
            title = "Morning Shuttle Train (Bottole -> CU)",
            category = RoutineCategory.SHUTTLE.name,
            location = "Platform 1 -> CU Station",
            dayOfWeek = "DAILY",
            startTimeMinutes = 7 * 60 + 40L,
            durationMinutes = 55L,
            completed = false,
            reminderEnabled = true,
            notes = "Arrive 10 mins early for a window seat"
        ),
        RoutineItem(
            userId = userId,
            title = "Core Department Lecture",
            category = RoutineCategory.CLASS.name,
            location = "Faculty Academic Building",
            dayOfWeek = "SUN",
            startTimeMinutes = 9 * 60 + 30L,
            durationMinutes = 60L,
            completed = false,
            reminderEnabled = true,
            notes = "Bring lecture notebook & calculator"
        ),
        RoutineItem(
            userId = userId,
            title = "Lunch & Mid-Day Break",
            category = RoutineCategory.MEAL.name,
            location = "CU Central Cafeteria / Hall Dining",
            dayOfWeek = "DAILY",
            startTimeMinutes = 13 * 60 + 15L,
            durationMinutes = 45L,
            completed = false,
            reminderEnabled = true,
            notes = "Hydrate and rest before afternoon labs"
        ),
        RoutineItem(
            userId = userId,
            title = "Central Library Focused Study",
            category = RoutineCategory.STUDY.name,
            location = "CU Central Library 2nd Floor",
            dayOfWeek = "DAILY",
            startTimeMinutes = 14 * 60 + 30L,
            durationMinutes = 90L,
            completed = false,
            reminderEnabled = true,
            notes = "2 Pomodoro blocks + quiz review"
        ),
        RoutineItem(
            userId = userId,
            title = "Evening Club & Campus Meet",
            category = RoutineCategory.EVENT.name,
            location = "Buddhijibi Chattar / Mukto Moncho",
            dayOfWeek = "TUE",
            startTimeMinutes = 16 * 60 + 30L,
            durationMinutes = 60L,
            completed = false,
            reminderEnabled = false,
            notes = "Campus cultural & study circle"
        ),
        RoutineItem(
            userId = userId,
            title = "Dinner & Night Study Prep",
            category = RoutineCategory.MEAL.name,
            location = "Residential Hall / Home",
            dayOfWeek = "DAILY",
            startTimeMinutes = 20 * 60L,
            durationMinutes = 40L,
            completed = false,
            reminderEnabled = true,
            notes = "Evening meal before night study session"
        )
    )
}
