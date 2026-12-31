"""Static catalog of practice scenarios served to the client."""

from app.schemas import Scenario, TutorTurn


def _scenario(id: str, icon: str, title: str, description: str, topic: str) -> Scenario:
    return Scenario(id=id, icon=icon, title=title, description=description, expected_topic=topic)


SCENARIOS: list[Scenario] = [
    _scenario("small_talk", "👋", "Small talk", "Casual conversation: greetings, hobbies, weekend plans.", "everyday casual conversation and getting to know each other"),
    _scenario("restaurant", "🍔", "At a restaurant", "Order food, ask about the menu, and pay the bill.", "ordering food and interacting with a waiter at a restaurant"),
    _scenario("travel", "🧭", "Travel & directions", "Ask for directions, buy tickets, check in at a hotel.", "traveling, asking for directions, and transport"),
    _scenario("job_interview", "💼", "Job interview", "Answer common interview questions and talk about your experience.", "a professional job interview"),
    _scenario("shopping", "👕", "Shopping", "Ask for sizes and prices, try things on, and pay.", "shopping for clothes or goods in a store"),
    _scenario("doctor", "🩺", "At the doctor", "Describe symptoms and understand the advice.", "a visit to the doctor's office"),
    _scenario("airport", "🛫", "At the airport", "Check in, go through security, and find your gate.", "checking in and boarding at the airport"),
    _scenario("work_meeting", "📊", "Work meeting", "Share updates, give opinions, and agree on next steps.", "a team meeting at work"),
    _scenario("movies", "🍿", "Movies & music", "Recommend films, series, and songs.", "talking about movies, series and music"),
]

# First line of the tutor and two possible answers, by topic.
_OPENINGS: dict[str, tuple[str, str, str]] = {
    "small_talk": ("Hi! It's nice to meet you. How is your day going?", "It's going well, thanks. And yours?", "I'm a bit tired, but I'm fine."),
    "restaurant": ("Good evening, and welcome! Here is the menu. What would you like to drink?", "Just water, please.", "What do you recommend?"),
    "travel": ("Hello! You look a little lost. Where do you want to go?", "I'm looking for the train station.", "How can I get to the city center?"),
    "job_interview": ("Good morning, and thank you for coming. Can you tell me about yourself?", "I'm an organized person and I like to learn.", "I have worked in this area for two years."),
    "shopping": ("Hi there! Welcome to our store. Are you looking for anything special?", "Yes, I'm looking for a jacket.", "I'm just looking, thank you."),
    "doctor": ("Hello, please sit down. What seems to be the problem today?", "I have a headache.", "I don't feel well since yesterday."),
    "airport": ("Good morning! May I see your passport, please? Where are you flying today?", "Here you are. I'm flying to London.", "Can I have a window seat?"),
    "work_meeting": ("Hi, everyone. Let's start the meeting. What did you work on this week?", "I finished the report.", "I had a problem with one task."),
    "movies": ("Hey! I want to watch something tonight. What movie do you recommend?", "I recommend a comedy.", "What kind of movies do you like?"),
}


def opening_for(topic: str | None) -> TutorTurn:
    """The tutor's first turn, without calling an LLM."""
    id = next((s.id for s in SCENARIOS if s.expected_topic == topic), None)
    if id is None:
        reply = "Hi! I'd love to talk about that with you. What do you want to tell me first?"
        return TutorTurn(reply=reply, is_on_topic=True)
    reply, *suggestions = _OPENINGS[id]
    return TutorTurn(reply=reply, is_on_topic=True, suggestions=suggestions)
