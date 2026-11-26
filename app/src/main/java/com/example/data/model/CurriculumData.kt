package com.example.data.model

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object CurriculumData {

    fun todayIsoDate(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(Date())
    }

    fun datePlusDays(days: Int): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, days)
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(cal.time)
    }

    val learningGoals = listOf(
        "Speak English Confidently",
        "Crack Job Interviews",
        "Improve Grammar & Fluency",
        "Business & Office English",
        "Daily Conversational English"
    )

    val speakingScenarios = listOf(
        "Self-introduction",
        "Talking with friends",
        "College conversations",
        "Restaurant conversations",
        "Shopping",
        "Asking directions",
        "Talking to teachers",
        "Office conversations",
        "Explaining software projects",
        "Professional discussions"
    )

    val conversationModes = listOf(
        "Free Conversation",
        "Topic-Based",
        "Situation-Based",
        "Beginner Friendly",
        "Professional",
        "English-Only",
        "English + Malayalam"
    )

    val jobRoles = listOf(
        "MERN Stack Developer",
        "Full Stack Developer",
        "Frontend Developer",
        "Backend Developer",
        "React Developer",
        "Node.js Developer",
        "Python Developer",
        "Java Developer",
        "Android Developer",
        "Data Analyst",
        "Software Tester",
        "UI/UX Designer",
        "DevOps Engineer",
        "Software Engineer"
    )

    val experienceLevels = listOf(
        "Fresher",
        "Internship",
        "0-1 Years",
        "1-3 Years",
        "3+ Years"
    )

    val interviewDifficulties = listOf("Beginner", "Intermediate", "Advanced")

    val interviewTypes = listOf(
        "HR Interview",
        "Technical Interview",
        "Behavioral Interview",
        "Project-Based Interview",
        "Communication Interview",
        "Complete Mock Interview"
    )

    val achievements = listOf(
        AchievementBadge("first_step", "First Step", "Completed your first English lesson", "star"),
        AchievementBadge("vocab_master", "Vocabulary Master", "Saved 5+ vocabulary words", "book"),
        AchievementBadge("grammar_champ", "Grammar Champion", "Completed 10+ grammar checks", "check"),
        AchievementBadge("speaking_starter", "Speaking Starter", "Started your first AI speaking session", "mic"),
        AchievementBadge("seven_day_streak", "Seven-Day Streak", "Practiced for 7 consecutive days", "flame"),
        AchievementBadge("conv_expert", "Conversation Expert", "Completed 5+ AI speaking sessions", "chat"),
        AchievementBadge("interview_ready", "Interview Ready", "Completed an AI Mock Interview", "work"),
        AchievementBadge("english_master", "English Master", "Earned 500+ total XP", "trophy")
    )

    val lessons: List<LessonItem> = listOf(
        // LEVEL 1 - BEGINNER
        LessonItem(
            id = "l1_greetings",
            level = ProficiencyLevel.BEGINNER,
            title = "Greetings & Daily Polite Phrases",
            subtitle = "Start conversations warmly at college, office, and daily life",
            xpReward = 35,
            durationMinutes = 5,
            keyPoints = listOf(
                "Use 'Good morning / Good afternoon / Good evening' for formal greetings.",
                "Use 'How are you doing?' or 'Nice to meet you' to sound natural.",
                "Always pair requests with 'Could you please...' instead of bare commands."
            ),
            examples = listOf(
                "Good morning! How are you doing today?" to "സുപ്രഭാതം! ഇന്ന് നിങ്ങൾക്ക് എങ്ങനെയുണ്ട്?",
                "Could you please repeat that slowly?" to "ദയവായി അത് പതുക്കെ ഒരിക്കൽ കൂടി പറയാമോ?",
                "It was lovely speaking with you." to "നിങ്ങളുമായി സംസാരിക്കാൻ കഴിഞ്ഞതിൽ സന്തോഷം."
            ),
            quiz = listOf(
                QuizQuestion(
                    prompt = "Which greeting is most polite when meeting an interviewer at 10 AM?",
                    options = listOf("Hey buddy!", "Good morning, nice to meet you.", "What's up?", "Good night!"),
                    correctIndex = 1,
                    explanationEn = "'Good morning, nice to meet you.' is warm and professional for morning meetings.",
                    explanationMl = "രാവിലെ ഒരു ഇന്റർവ്യൂവറെ കാണുമ്പോൾ 'Good morning, nice to meet you.' എന്നതാണ് ഏറ്റവും മാന്യമായ രീതി."
                ),
                QuizQuestion(
                    prompt = "Choose the most polite way to ask for help:",
                    options = listOf("Give me water.", "Water now.", "Could you please pass the water?", "Pass water."),
                    correctIndex = 2,
                    explanationEn = "Starting with 'Could you please...' softens requests and sounds polite.",
                    explanationMl = "'Could you please...' എന്ന് തുടങ്ങുന്നത് വളരെ വിനയമുള്ള ശൈലിയാണ്."
                )
            )
        ),
        LessonItem(
            id = "l1_self_intro",
            level = ProficiencyLevel.BEGINNER,
            title = "Confident Self-Introduction",
            subtitle = "Introduce your name, background, and interests cleanly",
            xpReward = 40,
            durationMinutes = 6,
            keyPoints = listOf(
                "Never say 'Myself Arjun'. Always say 'I am Arjun' or 'My name is Arjun'.",
                "Mention where you are from using 'I am from Kerala' or 'I hail from Kochi'.",
                "Share your current study/work role and one key hobby or goal."
            ),
            examples = listOf(
                "My name is Ananya, and I am a computer science student." to "എന്റെ പേര് അനന്യ, ഞാൻ ഒരു കമ്പ്യൂട്ടർ സയൻസ് വിദ്യാർത്ഥിയാണ്.",
                "I enjoy building mobile apps and learning new technologies." to "മൊബൈൽ ആപ്പുകൾ നിർമ്മിക്കുന്നതും പുതിയ സാങ്കേതികവിദ്യകൾ പഠിക്കുന്നതും എനിക്കിഷ്ടമാണ്."
            ),
            quiz = listOf(
                QuizQuestion(
                    prompt = "Which sentence is grammatically correct for introducing yourself?",
                    options = listOf("Myself Rahul from Kochi.", "I am Rahul, and I am from Kochi.", "Me Rahul from Kochi.", "I is Rahul."),
                    correctIndex = 1,
                    explanationEn = "Use 'I am [Name]' or 'My name is [Name]' rather than 'Myself [Name]'.",
                    explanationMl = "'Myself' എന്ന് സ്വയം പരിചയപ്പെടുത്താൻ ഉപയോഗിക്കരുത്; 'I am...' അല്ലെങ്കിൽ 'My name is...' ഉപയോഗിക്കുക."
                )
            )
        ),
        LessonItem(
            id = "l1_simple_present",
            level = ProficiencyLevel.BEGINNER,
            title = "Simple Present & Daily Routines",
            subtitle = "Talk about habits, routines, and facts accurately",
            xpReward = 40,
            durationMinutes = 6,
            keyPoints = listOf(
                "Add -s or -es to verbs for he/she/it: 'She works', 'He studies'.",
                "Use base verb for I/you/we/they: 'I wake up at 6 AM'.",
                "Use 'do not (don't)' and 'does not (doesn't)' for negatives."
            ),
            examples = listOf(
                "I practice English every morning for 15 minutes." to "ഞാൻ എല്ലാ ദിവസവും രാവിലെ 15 മിനിറ്റ് ഇംഗ്ലീഷ് പരിശീലിക്കുന്നു.",
                "She writes clean Kotlin code at her office." to "അവൾ തന്റെ ഓഫീസിൽ വൃത്തിയുള്ള കോട്ട്ലിൻ കോഡ് എഴുതുന്നു."
            ),
            quiz = listOf(
                QuizQuestion(
                    prompt = "Select the correct sentence:",
                    options = listOf("He go to college every day.", "He goes to college every day.", "He going to college every day.", "He gone to college every day."),
                    correctIndex = 1,
                    explanationEn = "With singular third-person 'He', simple present takes '-es': 'goes'.",
                    explanationMl = "'He' (singular) കൂടെ simple present tense-ൽ 'goes' ഉപയോഗിക്കണം."
                )
            )
        ),

        // LEVEL 2 - ELEMENTARY
        LessonItem(
            id = "l2_tenses_core",
            level = ProficiencyLevel.ELEMENTARY,
            title = "Present, Past & Future Tenses",
            subtitle = "Switch smoothly between yesterday, today, and tomorrow",
            xpReward = 45,
            durationMinutes = 7,
            keyPoints = listOf(
                "Past completed actions use V2: 'I went', 'I completed', 'I met'.",
                "Never combine 'did' with V2: say 'Did you go?' NOT 'Did you went?'.",
                "Use 'will' or 'going to' for clear future plans."
            ),
            examples = listOf(
                "Yesterday, I went to the library with my friends." to "ഇന്നലെ ഞാൻ കൂട്ടുകാരോടൊപ്പം ലൈബ്രറിയിൽ പോയി.",
                "Tomorrow, I will prepare for my technical interview." to "നാളെ ഞാൻ എന്റെ ടെക്നിക്കൽ ഇന്റർവ്യൂവിനായി തയ്യാറെടുക്കും."
            ),
            quiz = listOf(
                QuizQuestion(
                    prompt = "Correct the mistake: 'I am go to college yesterday.'",
                    options = listOf("I going to college yesterday.", "I went to college yesterday.", "I will go to college yesterday.", "I goes to college yesterday."),
                    correctIndex = 1,
                    explanationEn = "'Yesterday' refers to a finished past event, so use simple past 'went'.",
                    explanationMl = "ഇന്നലെ നടന്ന കാര്യമായതിനാൽ past tense ആയ 'went' ഉപയോഗിക്കണം."
                ),
                QuizQuestion(
                    prompt = "Which past tense question is correct?",
                    options = listOf("Did you finished the task?", "Did you finish the task?", "Do you finished the task?", "Was you finish the task?"),
                    correctIndex = 1,
                    explanationEn = "After 'Did', always use the base form of the verb ('finish').",
                    explanationMl = "'Did' ഉപയോഗിച്ചാൽ ക്രിയയുടെ അടിസ്ഥാന രൂപം ('finish') മാത്രമേ ഉപയോഗിക്കാവൂ."
                )
            )
        ),
        LessonItem(
            id = "l2_describing",
            level = ProficiencyLevel.ELEMENTARY,
            title = "Describing People & Places",
            subtitle = "Use vivid adjectives and clear connectors in conversation",
            xpReward = 45,
            durationMinutes = 6,
            keyPoints = listOf(
                "Pair personality adjectives with a short reason: 'helpful because...'",
                "Use 'located in', 'known for', and 'surrounded by' when describing places."
            ),
            examples = listOf(
                "My mentor is patient and explains complex topics clearly." to "എന്റെ മെന്റർ ക്ഷമയുള്ളയാളാണ്, സങ്കീർണ്ണമായ വിഷയങ്ങൾ വ്യക്തമായി വിശദീകരിക്കുന്നു.",
                "Kochi is a vibrant coastal city known for its tech parks." to "ടെക് പാർക്കുകൾക്ക് പേരുകേട്ട മനോഹരമായ ഒരു തീരദേശ നഗരമാണ് കൊച്ചി."
            ),
            quiz = listOf(
                QuizQuestion(
                    prompt = "Which phrase best completes: 'Munnar is ___ its tea plantations.'",
                    options = listOf("known for", "knowing to", "know with", "known at"),
                    correctIndex = 0,
                    explanationEn = "'Known for' is the natural collocation for describing what a place is famous for.",
                    explanationMl = "ഒരു സ്ഥലം എന്തിനാണ് പ്രശസ്തമെന്ന് പറയാൻ 'known for' ഉപയോഗിക്കുന്നു."
                )
            )
        ),

        // LEVEL 3 - INTERMEDIATE
        LessonItem(
            id = "l3_opinions",
            level = ProficiencyLevel.INTERMEDIATE,
            title = "Expressing Opinions & Group Discussions",
            subtitle = "Agree, disagree politely, and support your point with reasons",
            xpReward = 55,
            durationMinutes = 8,
            keyPoints = listOf(
                "Open opinions with 'In my view...', 'From my perspective...', or 'I strongly believe...'.",
                "Disagree respectfully: 'I see your point; however, I think...'.",
                "Structure points using PREP: Point → Reason → Example → Point."
            ),
            examples = listOf(
                "I see your point; however, remote work also improves focus." to "നിങ്ങളുടെ അഭിപ്രായം ഞാൻ മനസ്സിലാക്കുന്നു; എങ്കിലും റിമോട്ട് വർക്ക് ശ്രദ്ധ വർദ്ധിപ്പിക്കുന്നു.",
                "From my perspective, consistent practice beats memorizing rules." to "എന്റെ കാഴ്ചപ്പാടിൽ, നിയമങ്ങൾ കാണാതെ പഠിക്കുന്നതിനേക്കാൾ മികച്ചത് തുടർച്ചയായ പരിശീലനമാണ്."
            ),
            quiz = listOf(
                QuizQuestion(
                    prompt = "What is the most professional way to disagree in a group discussion?",
                    options = listOf("You are completely wrong.", "That makes no sense.", "I appreciate your point, though I look at it slightly differently.", "Stop talking."),
                    correctIndex = 2,
                    explanationEn = "Acknowledging the speaker first keeps group discussions constructive and mature.",
                    explanationMl = "മറ്റൊരാളുടെ അഭിപ്രായത്തെ മാനിച്ചുകൊണ്ട് സ്വന്തം കാഴ്ചപ്പാട് അവതരിപ്പിക്കുന്നതാണ് പ്രൊഫഷണൽ രീതി."
                )
            )
        ),
        LessonItem(
            id = "l3_storytelling",
            level = ProficiencyLevel.INTERMEDIATE,
            title = "Storytelling & Sentence Fluency",
            subtitle = "Connect ideas naturally using transitions and clear pacing",
            xpReward = 55,
            durationMinutes = 8,
            keyPoints = listOf(
                "Use sequence markers: 'Initially...', 'After that...', 'As a result...', 'Eventually...'.",
                "Avoid repeating 'and then... and then...'; vary sentence lengths."
            ),
            examples = listOf(
                "Initially, I struggled with speaking, yet daily practice transformed my confidence." to "തുടക്കത്തിൽ സംസാരിക്കാൻ ബുദ്ധിമുട്ടിയിരുന്നെങ്കിലും, ദിനവും പരിശീലിച്ചത് എന്റെ ആത്മവിശ്വാസം കൂട്ടി."
            ),
            quiz = listOf(
                QuizQuestion(
                    prompt = "Choose the best transition for showing a result:",
                    options = listOf("Although", "As a result", "Meanwhile", "Unless"),
                    correctIndex = 1,
                    explanationEn = "'As a result' clearly introduces the outcome of an action.",
                    explanationMl = "ഒരു പ്രവൃത്തിയുടെ ഫലം കാണിക്കാൻ 'As a result' ഉപയോഗിക്കുന്നു."
                )
            )
        ),

        // LEVEL 4 - UPPER INTERMEDIATE
        LessonItem(
            id = "l4_business",
            level = ProficiencyLevel.UPPER_INTERMEDIATE,
            title = "Business English & Formal Communication",
            subtitle = "Write crisp emails, lead standups, and sound executive-ready",
            xpReward = 65,
            durationMinutes = 9,
            keyPoints = listOf(
                "Replace vague phrases ('do the needful') with clear action items ('Please review by Friday').",
                "Use concise status updates: Completed → In Progress → Blockers."
            ),
            examples = listOf(
                "Could we align on the API contract before Friday's sprint review?" to "വെള്ളിയാഴ്ചത്തെ സ്പ്രിന്റ് റിവ്യൂവിന് മുൻപ് API കരാറിൽ നമുക്ക് ധാരണയിലെത്താമോ?",
                "I will follow up with the updated metrics by end of day." to "ഇന്ന് വൈകുന്നേരത്തിനകം പുതുക്കിയ വിവരങ്ങളുമായി ഞാൻ മറുപടി നൽകാം."
            ),
            quiz = listOf(
                QuizQuestion(
                    prompt = "Which email closing sentence is clearer and more modern?",
                    options = listOf("Kindly do the needful asap.", "Please share your feedback by Thursday 4 PM.", "Reply fast.", "Revert back same."),
                    correctIndex = 1,
                    explanationEn = "Specific action + deadline is clear, polite, and internationally standard.",
                    explanationMl = "കൃത്യമായ നിർദ്ദേശവും സമയപരിധിയും നൽകുന്നതാണ് ആധുനിക ബിസിനസ്സ് ഇംഗ്ലീഷ് ശൈലി."
                )
            )
        ),
        LessonItem(
            id = "l4_tech_explain",
            level = ProficiencyLevel.UPPER_INTERMEDIATE,
            title = "Explaining Technical Projects Clearly",
            subtitle = "Present architecture, trade-offs, and your exact impact",
            xpReward = 65,
            durationMinutes = 10,
            keyPoints = listOf(
                "Follow Problem → Architecture → My Contribution → Measurable Result.",
                "Explain 'why' you chose a technology, not just a list of tools."
            ),
            examples = listOf(
                "We adopted indexing on user queries, reducing response latency by 45%." to "യൂസർ ക്വറികളിൽ ഇൻഡെക്സിംഗ് ഉപയോഗിച്ചതിലൂടെ പ്രതികരണ സമയം 45% കുറയ്ക്കാൻ സാധിച്ചു."
            ),
            quiz = listOf(
                QuizQuestion(
                    prompt = "What makes a software project explanation stand out in interviews?",
                    options = listOf("Listing 20 buzzwords quickly", "Explaining the problem, your ownership, and measurable impact", "Reading code line by line", "Saying the team did everything"),
                    correctIndex = 1,
                    explanationEn = "Interviewers look for clear ownership, architectural reasoning, and real impact.",
                    explanationMl = "പ്രശ്നവും നിങ്ങളുടെ പങ്കും ലഭിച്ച ഫലവും വ്യക്തമായി വിശദീകരിക്കുന്നതാണ് മികച്ച രീതി."
                )
            )
        ),

        // LEVEL 5 - ADVANCED
        LessonItem(
            id = "l5_interview_mastery",
            level = ProficiencyLevel.ADVANCED,
            title = "STAR Method & Executive Interview Communication",
            subtitle = "Answer behavioral and leadership questions with precision",
            xpReward = 80,
            durationMinutes = 10,
            keyPoints = listOf(
                "STAR = Situation (15%) → Task (15%) → Action (50%) → Result (20%).",
                "Pause briefly before answering tough questions: 'That's a great question—let me break it down into two parts.'"
            ),
            examples = listOf(
                "To resolve the production outage, I isolated the memory leak and added automated alerts." to "പ്രൊഡക്ഷൻ തകരാർ പരിഹരിക്കാൻ ഞാൻ മെമ്മറി ലീക്ക് കണ്ടെത്തുകയും ഓട്ടോമേറ്റഡ് അലേർട്ടുകൾ ചേർക്കുകയും ചെയ്തു."
            ),
            quiz = listOf(
                QuizQuestion(
                    prompt = "Which part of a STAR behavioral answer should receive the most focus?",
                    options = listOf("Situation background", "Action you personally took", "Unrelated hobbies", "Company history"),
                    correctIndex = 1,
                    explanationEn = "Interviewers evaluate your personal decision-making and execution in the Action step.",
                    explanationMl = "നിങ്ങൾ വ്യക്തിപരമായി എടുത്ത നടപടികൾക്കാണ് (Action) STAR രീതിയിൽ ഏറ്റവും പ്രാധാന്യം നൽകേണ്ടത്."
                )
            )
        ),
        LessonItem(
            id = "l5_public_speaking",
            level = ProficiencyLevel.ADVANCED,
            title = "Public Speaking & Persuasive Presentations",
            subtitle = "Hook audiences, signpost transitions, and handle Q&A calmly",
            xpReward = 80,
            durationMinutes = 10,
            keyPoints = listOf(
                "Signpost your talk: 'First we'll examine...', 'Next...', 'To wrap up...'.",
                "Use strategic pauses instead of filler words like 'um', 'actually', 'like'."
            ),
            examples = listOf(
                "Let me highlight three key takeaways before we open the floor for questions." to "ചോദ്യങ്ങൾക്ക് മുൻപായി മൂന്ന് പ്രധാന കാര്യങ്ങൾ ഞാൻ എടുത്തുപറയാം."
            ),
            quiz = listOf(
                QuizQuestion(
                    prompt = "What is the best alternative to filler words like 'um' or 'uh'?",
                    options = listOf("Speak twice as fast", "Take a calm 1-second silent pause", "Repeat the previous sentence", "Apologize repeatedly"),
                    correctIndex = 1,
                    explanationEn = "A brief deliberate pause sounds composed and gives listeners time to absorb your point.",
                    explanationMl = "'Um', 'uh' എന്നിവയ്ക്ക് പകരം ഒരു നിമിഷം നിശ്ശബ്ദമായി നിർത്തുന്നത് ആത്മവിശ്വാസം പ്രകടിപ്പിക്കും."
                )
            )
        )
    )

    val grammarTopics: List<GrammarTopic> = listOf(
        GrammarTopic(
            id = "g_parts_speech",
            title = "Parts of Speech",
            summaryEn = "Nouns name things, verbs express actions, adjectives describe nouns, and adverbs modify verbs or adjectives.",
            summaryMl = "നാമം (Noun), ക്രിയ (Verb), വിശേഷണം (Adjective), ക്രിയാവിശേഷണം (Adverb) എന്നിവ വാക്യങ്ങളുടെ അടിസ്ഥാന ഘടകങ്ങളാണ്.",
            examples = listOf(
                "She speaks fluent." to "She speaks fluently. (Adverb modifies 'speaks')",
                "He is a brilliance engineer." to "He is a brilliant engineer. (Adjective modifies 'engineer')"
            ),
            quiz = listOf(
                QuizQuestion(
                    prompt = "Choose the correct word: 'He explained the algorithm ___.'",
                    options = listOf("clear", "clearly", "clarity", "clearness"),
                    correctIndex = 1,
                    explanationEn = "'Clearly' is an adverb modifying the verb 'explained'.",
                    explanationMl = "'Explained' എന്ന ക്രിയയെ വിശേഷിപ്പിക്കാൻ 'clearly' (adverb) ഉപയോഗിക്കണം."
                )
            )
        ),
        GrammarTopic(
            id = "g_tenses",
            title = "Tenses",
            summaryEn = "Match verb tense to time markers: yesterday → Past Simple, right now → Present Continuous, since/for → Present Perfect.",
            summaryMl = "സമയത്തിനനുസരിച്ച് ക്രിയയുടെ രൂപം മാറ്റണം: ഇന്നലെ (Past), ഇപ്പോൾ (Present Continuous), ഇതുവരെ (Present Perfect).",
            examples = listOf(
                "I am living in Kochi since 2022." to "I have been living in Kochi since 2022.",
                "She didn't went to office." to "She didn't go to the office."
            ),
            quiz = listOf(
                QuizQuestion(
                    prompt = "Fill in the blank: 'I ___ working on this project since January.'",
                    options = listOf("am", "have been", "was", "will"),
                    correctIndex = 1,
                    explanationEn = "Use Present Perfect Continuous ('have been working') with 'since' for ongoing actions.",
                    explanationMl = "'Since' ചേർത്ത് തുടരുന്ന പ്രവൃത്തി പറയാൻ 'have been working' ഉപയോഗിക്കണം."
                )
            )
        ),
        GrammarTopic(
            id = "g_articles",
            title = "Articles (a, an, the)",
            summaryEn = "Use 'a' before consonant sounds, 'an' before vowel sounds (an hour, a university), and 'the' for specific items.",
            summaryMl = "സ്വരാക്ഷര ശബ്ദത്തിന് മുൻപ് 'an', വ്യഞ്ജന ശബ്ദത്തിന് മുൻപ് 'a', പ്രത്യേകമായവയ്ക്ക് 'the' ഉപയോഗിക്കുന്നു.",
            examples = listOf(
                "She is a honest leader." to "She is an honest leader. ('h' is silent)",
                "He studied at an university." to "He studied at a university. ('yu' consonant sound)"
            ),
            quiz = listOf(
                QuizQuestion(
                    prompt = "Choose the right article: 'It took ___ hour to deploy the app.'",
                    options = listOf("a", "an", "the", "no article"),
                    correctIndex = 1,
                    explanationEn = "'Hour' begins with a vowel sound (/aʊər/), so it takes 'an'.",
                    explanationMl = "'Hour' എന്നതിൽ 'h' നിശ്ശബ്ദമാണ്, സ്വരശബ്ദമായതിനാൽ 'an' ഉപയോഗിക്കണം."
                )
            )
        ),
        GrammarTopic(
            id = "g_prepositions",
            title = "Prepositions (in, on, at)",
            summaryEn = "Time & Place rule: AT for exact points (at 9 AM, at the office), ON for days/surfaces (on Monday), IN for months/years/cities (in Kerala).",
            summaryMl = "കൃത്യസമയത്തിന് 'at', ദിവസങ്ങൾക്ക് 'on', മാസങ്ങൾ/വർഷങ്ങൾ/നഗരങ്ങൾ എന്നിവയ്ക്ക് 'in' ഉപയോഗിക്കുക.",
            examples = listOf(
                "The interview is in Monday at morning." to "The interview is on Monday in the morning.",
                "Let's discuss about the project." to "Let's discuss the project. (No 'about' after discuss)"
            ),
            quiz = listOf(
                QuizQuestion(
                    prompt = "Choose the correct sentence:",
                    options = listOf("We discussed about the API.", "We discussed the API.", "We discussed on the API.", "We discussed for the API."),
                    correctIndex = 1,
                    explanationEn = "'Discuss' is transitive and never takes 'about' directly after it.",
                    explanationMl = "'Discuss' എന്നതിനുശേഷം 'about' ചേർക്കേണ്ടതില്ല."
                )
            )
        ),
        GrammarTopic(
            id = "g_sva",
            title = "Subject-Verb Agreement",
            summaryEn = "Singular subjects take singular verbs; plural subjects take plural verbs. Words like 'Everyone', 'Each', and 'Neither' are singular.",
            summaryMl = "ഏകവചന കർത്താവിന് ഏകവചന ക്രിയയും, ബഹുവചന കർത്താവിന് ബഹുവചന ക്രിയയും ഉപയോഗിക്കണം. 'Everyone', 'Each' എന്നിവ ഏകവചനമാണ്.",
            examples = listOf(
                "Everyone have submitted the resume." to "Everyone has submitted the resume.",
                "One of my friends are a designer." to "One of my friends is a designer."
            ),
            quiz = listOf(
                QuizQuestion(
                    prompt = "Select the correct verb: 'Each of the candidates ___ prepared well.'",
                    options = listOf("have", "has", "are", "were"),
                    correctIndex = 1,
                    explanationEn = "'Each' is always singular, so use 'has'.",
                    explanationMl = "'Each' എപ്പോഴും ഏകവചനമായതിനാൽ 'has' ഉപയോഗിക്കണം."
                )
            )
        ),
        GrammarTopic(
            id = "g_voice",
            title = "Active & Passive Voice",
            summaryEn = "Use Active Voice in interviews to highlight your ownership ('I built the API') and Passive Voice when the action matters more than the doer.",
            summaryMl = "ഇന്റർവ്യൂകളിൽ നിങ്ങളുടെ പങ്ക് വ്യക്തമാക്കാൻ Active Voice ('I built...') ഉപയോഗിക്കുന്നതാണ് ഉചിതം.",
            examples = listOf(
                "The feature was developed by me." to "I developed the feature. (Stronger active impact)"
            ),
            quiz = listOf(
                QuizQuestion(
                    prompt = "Which sentence is in Active Voice?",
                    options = listOf("The bug was fixed by Priya.", "Priya fixed the bug.", "The bug has been fixed.", "The bug will be fixed."),
                    correctIndex = 1,
                    explanationEn = "In Active Voice, the subject ('Priya') performs the action directly.",
                    explanationMl = "കർത്താവ് (Priya) നേരിട്ട് പ്രവൃത്തി ചെയ്യുന്നതാണ് Active Voice."
                )
            )
        ),
        GrammarTopic(
            id = "g_speech",
            title = "Direct & Indirect Speech",
            summaryEn = "When reporting someone's words in the past, shift present verbs one step back ('is' → 'was', 'will' → 'would').",
            summaryMl = "മറ്റൊരാൾ പറഞ്ഞ കാര്യം പിന്നീട് റിപ്പോർട്ട് ചെയ്യുമ്പോൾ tense ഒരു പടി പിന്നോട്ട് മാറും ('will' → 'would').",
            examples = listOf(
                "He said that he will call me." to "He said that he would call me."
            ),
            quiz = listOf(
                QuizQuestion(
                    prompt = "Convert to indirect speech: She said, 'I am ready.'",
                    options = listOf("She said that she is ready.", "She said that she was ready.", "She said that I was ready.", "She says she was ready."),
                    correctIndex = 1,
                    explanationEn = "In reported past speech, 'I am' shifts to 'she was'.",
                    explanationMl = "Past reporting verb ('said') ഉള്ളതിനാൽ 'am' എന്നത് 'was' ആയി മാറും."
                )
            )
        ),
        GrammarTopic(
            id = "g_structure",
            title = "Sentence Structure",
            summaryEn = "Combine short choppy sentences using conjunctions (because, although, while) to sound fluent and mature.",
            summaryMl = "ചെറിയ വാക്യങ്ങളെ 'because', 'although', 'while' എന്നിവ ഉപയോഗിച്ച് ചേർത്താൽ ഒഴുക്കോടെ സംസാരിക്കാം.",
            examples = listOf(
                "Although it was late, but I finished the code." to "Although it was late, I finished the code. (Never use 'although' and 'but' together)"
            ),
            quiz = listOf(
                QuizQuestion(
                    prompt = "Choose the correct sentence:",
                    options = listOf("Although he was tired, but he practiced.", "Although he was tired, he practiced.", "Though tired, but practiced.", "He was tired although he practiced."),
                    correctIndex = 1,
                    explanationEn = "Never pair 'Although/Though' with 'but' in the same sentence.",
                    explanationMl = "'Although' ഉപയോഗിക്കുന്ന വാക്യത്തിൽ 'but' ഒരുമിച്ച് ഉപയോഗിക്കരുത്."
                )
            )
        ),
        GrammarTopic(
            id = "g_common_mistakes",
            title = "Common English Mistakes",
            summaryEn = "Watch out for common Indian-English traps: 'revert back', 'return back', 'cope up with', and 'informations'.",
            summaryMl = "'Return back', 'revert back', 'cope up with', 'informations' എന്നിവ സാധാരണയായി വരുന്ന തെറ്റുകളാണ്.",
            examples = listOf(
                "Please revert back to my email." to "Please reply to my email.",
                "She shared useful informations." to "She shared useful information. (Uncountable)"
            ),
            quiz = listOf(
                QuizQuestion(
                    prompt = "Which sentence has NO mistake?",
                    options = listOf("I will return back tomorrow.", "I can cope up with pressure.", "Thank you for the valuable feedback.", "Give me some advices."),
                    correctIndex = 2,
                    explanationEn = "'Feedback', 'advice', and 'information' are uncountable; 'return' already means 'back'.",
                    explanationMl = "'Feedback', 'advice', 'information' എന്നിവയ്ക്ക് ബഹുവചന രൂപം ('s') ഇല്ല."
                )
            )
        )
    )

    val starterVocabulary: List<SavedVocabItem> = listOf(
        SavedVocabItem(
            id = "starter_articulate",
            word = "Articulate",
            meaning = "Able to express thoughts and ideas clearly and effectively.",
            malayalamMeaning = "ആശയങ്ങൾ വ്യക്തമായും ഭംഗിയായും അവതരിപ്പിക്കാൻ കഴിവുള്ള",
            exampleSentence = "During the panel interview, she gave an articulate overview of her project.",
            synonyms = listOf("Eloquent", "Clear", "Expressive"),
            antonyms = listOf("Unclear", "Hesitant")
        ),
        SavedVocabItem(
            id = "starter_scalable",
            word = "Scalable",
            meaning = "Capable of handling increased workload or growth smoothly.",
            malayalamMeaning = "ആവശ്യത്തിനനുസരിച്ച് വികസിപ്പിക്കാൻ സാധിക്കുന്ന",
            exampleSentence = "We designed a scalable backend API that supports thousands of users.",
            synonyms = listOf("Expandable", "Adaptable", "Flexible"),
            antonyms = listOf("Rigid", "Limited")
        ),
        SavedVocabItem(
            id = "starter_concise",
            word = "Concise",
            meaning = "Giving a lot of information clearly in just a few words.",
            malayalamMeaning = "ചുരുങ്ങിയ വാക്കുകളിൽ വ്യക്തമായ ആശയം നൽകുന്ന",
            exampleSentence = "Keep your self-introduction concise and under ninety seconds.",
            synonyms = listOf("Brief", "Succinct", "Crisp"),
            antonyms = listOf("Wordy", "Rambling")
        ),
        SavedVocabItem(
            id = "starter_collaborate",
            word = "Collaborate",
            meaning = "Work jointly with others toward a shared goal.",
            malayalamMeaning = "മറ്റുള്ളവരുമായി സഹകരിച്ച് പ്രവർത്തിക്കുക",
            exampleSentence = "I collaborated with UI designers to improve onboarding conversion.",
            synonyms = listOf("Cooperate", "Partner", "Team up"),
            antonyms = listOf("Compete", "Isolate")
        ),
        SavedVocabItem(
            id = "starter_proactive",
            word = "Proactive",
            meaning = "Taking initiative to prevent problems before they happen.",
            malayalamMeaning = "പ്രശ്നങ്ങൾ ഉണ്ടാകുന്നതിന് മുൻപ് തന്നെ മുൻകൈയെടുത്ത് പ്രവർത്തിക്കുന്ന",
            exampleSentence = "Taking a proactive approach helped our team ship ahead of schedule.",
            synonyms = listOf("Initiative-taking", "Forward-thinking"),
            antonyms = listOf("Passive", "Reactive")
        ),
        SavedVocabItem(
            id = "starter_resilient",
            word = "Resilient",
            meaning = "Able to recover quickly from difficulties or setbacks.",
            malayalamMeaning = "പ്രതിസന്ധികളിൽ നിന്ന് വേഗത്തിൽ കരകയറാൻ കഴിവുള്ള",
            exampleSentence = "Building resilient systems means handling network failures gracefully.",
            synonyms = listOf("Adaptable", "Strong", "Tough"),
            antonyms = listOf("Fragile", "Vulnerable")
        ),
        SavedVocabItem(
            id = "starter_mitigate",
            word = "Mitigate",
            meaning = "Make a risk, problem, or negative impact less severe.",
            malayalamMeaning = "ഒരു പ്രശ്നത്തിന്റെയോ അപകടത്തിന്റെയോ തീവ്രത കുറയ്ക്കുക",
            exampleSentence = "We added input validation to mitigate security risks.",
            synonyms = listOf("Reduce", "Ease", "Minimize"),
            antonyms = listOf("Worsen", "Intensify")
        ),
        SavedVocabItem(
            id = "starter_persuasive",
            word = "Persuasive",
            meaning = "Good at convincing others through clear reasoning.",
            malayalamMeaning = "മറ്റുള്ളവരെ യുക്തിപൂർവ്വം ബോധ്യപ്പെടുത്താൻ കഴിവുള്ള",
            exampleSentence = "Her persuasive presentation convinced stakeholders to adopt Kotlin.",
            synonyms = listOf("Convincing", "Compelling"),
            antonyms = listOf("Unconvincing", "Weak")
        )
    )

    val allDailyChallenges: List<DailyChallenge> = listOf(
        DailyChallenge(
            id = "ch_vocab_5",
            category = "Vocabulary",
            title = "Master 3 Career Power Words",
            description = "Use words like 'Articulate', 'Scalable', or 'Proactive' in a sentence.",
            instructions = "Write 2 original sentences using professional vocabulary words.",
            difficulty = "Beginner",
            xpReward = 35,
            samplePrompt = "I took a proactive approach to make our app scalable."
        ),
        DailyChallenge(
            id = "ch_grammar_past",
            category = "Grammar",
            title = "Past Tense Precision",
            description = "Describe what you accomplished yesterday using correct past tense.",
            instructions = "Write 3 sentences about yesterday without mixing present and past verbs.",
            difficulty = "Beginner",
            xpReward = 40,
            samplePrompt = "Yesterday, I studied React Hooks and built a login screen."
        ),
        DailyChallenge(
            id = "ch_speaking_intro",
            category = "Speaking",
            title = "60-Second Self-Introduction",
            description = "Introduce yourself clearly with your background and career goal.",
            instructions = "Speak or type a 3-sentence professional self-introduction for AI check.",
            difficulty = "Intermediate",
            xpReward = 50,
            samplePrompt = "Hello, I am Arjun from Kerala, and I build full-stack web and mobile apps."
        ),
        DailyChallenge(
            id = "ch_sentence_form",
            category = "Sentence Formation",
            title = "Describe Your Daily Routine",
            description = "Practice simple present tense and time prepositions (at, in, on).",
            instructions = "Write 3 clear sentences describing your morning and study routine.",
            difficulty = "Beginner",
            xpReward = 35,
            samplePrompt = "I wake up at 6:30 AM and practice English communication before college."
        ),
        DailyChallenge(
            id = "ch_interview_project",
            category = "Interview",
            title = "Explain Your Favourite Project",
            description = "Summarize a project using Problem → Tech Stack → Impact.",
            instructions = "Write a concise 3-sentence pitch explaining one project you built.",
            difficulty = "Intermediate",
            xpReward = 55,
            samplePrompt = "I built SpeakUp to help learners practice English with instant AI feedback."
        ),
        DailyChallenge(
            id = "ch_conversation_tech",
            category = "Conversation",
            title = "Explain Your Favourite Technology",
            description = "Share why you enjoy a programming language or framework.",
            instructions = "Write 3 sentences explaining why you like your favourite tech stack.",
            difficulty = "Intermediate",
            xpReward = 45,
            samplePrompt = "I love Kotlin and Jetpack Compose because they make Android UI fast and declarative."
        ),
        DailyChallenge(
            id = "ch_reading_clarity",
            category = "Reading",
            title = "Rewrite a Formal Email",
            description = "Turn a casual request into polite, concise business English.",
            instructions = "Rewrite 'Send me the report fast' as a polite professional message.",
            difficulty = "Intermediate",
            xpReward = 40,
            samplePrompt = "Could you please share the updated report by 5 PM today? Thank you!"
        ),
        DailyChallenge(
            id = "ch_listening_shadow",
            category = "Listening",
            title = "Listen & Repeat Fluency Drill",
            description = "Listen to a natural English phrase and repeat it cleanly.",
            instructions = "Tap Listen, then type or speak the polished professional phrasing.",
            difficulty = "Beginner",
            xpReward = 40,
            samplePrompt = "I appreciate the opportunity to walk you through my technical background."
        )
    )

    fun todaysChallenges(): List<DailyChallenge> {
        val dayOfYear = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
        val total = allDailyChallenges.size
        return (0 until 4).map { offset ->
            allDailyChallenges[(dayOfYear + offset) % total]
        }
    }
}
