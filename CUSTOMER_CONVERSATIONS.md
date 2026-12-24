# Customer Conversations (`CUSTOMER_CONVERSATIONS.md`)

Notes from three 10–15 minute voice calls with developers building with Gemini and Claude APIs (preserving verbatim Hinglish quotes alongside concise English translations).

## Conversation 1 — Kshitiz Srivastava

- **Name:** Kshitiz Srivastava
- **Role:** Frontend Developer (Smart India Hackathon 2025 participant, GBPUAT)
- **Company Stage:** Student-led hackathon prototype
- **Approximate Monthly LLM Spend:** $0/month (Google Gemini API free tier)

During our conversation about Smart India Hackathon 2025, Kshitiz walked through how his team integrates LLM APIs into frontend workflows for rapid UI generation and feature prototyping. Even though they call the Gemini API directly with keys, hackathon timelines mean teams optimize for shipping working demos quickly rather than inspecting token prices across providers.

**Direct quotes:**
1. *"Hum mostly Gemini API use karte hain because hackathon ke time free tier hamare requirements ke liye sufficient tha."* (We mostly use the Gemini API because during the hackathon the free tier was sufficient for our requirements.)
2. *"Frontend development mein AI ka use mainly components generate karne aur development fast karne ke liye hota hai."* (In frontend development, AI is mainly used for generating components and speeding up development.)
3. *"Honestly, development ke time hum itna API pricing compare nahi karte. Jo model easily kaam kar raha hota hai, wahi use kar lete hain."* (Honestly, during development we don't compare API pricing much. Whichever model works easily, we just use that one.)

**Most Surprising Thing:** Early builders rarely look at a pricing page before hardcoding a model; ease of integration decides the default model long before cost matters.

**What It Changed in the Product:** Reinforced keeping **Plain-English Intake** and one-click presets (`Support + Tagger`, `Code Agent`) friction-free right above the manual form, plus exposing our **Model Rates** comparison tab upfront without requiring login.

---

## Conversation 2 — Harsh Shah

- **Name:** Harsh Shah
- **Role:** Backend Developer (Smart India Hackathon 2025 participant, GBPUAT)
- **Company Stage:** Student-led hackathon prototype
- **Approximate Monthly LLM Spend:** $0/month (Google Gemini API free tier)

Harsh handled backend API integrations during SIH 2025 and shared how backend developers think once an app moves past initial testing. Using Gemini's free tier removed early billing anxiety while wiring endpoints, but multi-step backend flows multiply request counts fast when multiple services invoke an LLM per user action.

**Direct quotes:**
1. *"Backend integrations mein Gemini ka free API tier kaafi convenient tha because development ke time spending ki tension nahi thi."* (For backend integrations, Gemini's free API tier was quite convenient because there was no spending stress during development.)
2. *"Jab application mein API requests increase hone lagti hain, tab cost management important ho jata hai."* (When API requests in an application start increasing, cost management becomes important.)
3. *"Har task ke liye powerful model use karna zaroori nahi hai. Simple tasks cheaper models se bhi handle ho sakte hain."* (It isn't necessary to use a powerful model for every task. Simple tasks can be handled by cheaper models too.)

**Most Surprising Thing:** Free-tier convenience hides request fan-out; backend teams only notice model overspending once request volume compounds across endpoints.

**What It Changed in the Product:** Shaped the multi-line **Workload Builder** (letting teams separate simple background tagging from heavier endpoints), volume-scaled **Monthly Request** inputs, and per-line **Top 3 Model Options** showing explicit quality/cost trade-offs per task type.

---

## Conversation 3 — Harshit Pandey

- **Name:** Harshit Pandey
- **Role:** Software Developer, Amrutam Pharmaceuticals (GBPUAT alumnus)
- **Company Stage:** Established business + personal developer workflows
- **Approximate Monthly LLM Spend:** $20–$50/month (personal Claude API key used across personal and company projects)

Harshit talked about bridging AI-assisted workflows across side projects and professional software development at an established company. Rather than billing everything through a dedicated corporate FinOps budget, he uses his own Claude API key across both personal tools and workplace engineering tasks, making monthly out-of-pocket spend tangible immediately.

**Direct quotes:**
1. *"Main personally Claude API use karta hoon, aur monthly around $20–$50 tak spend ho jata hai."* (I personally use the Claude API, and my monthly spend comes out to around $20–$50.)
2. *"Personal projects ke saath-saath company projects mein bhi AI tools ka use hota hai."* (Alongside personal projects, AI tools get used in company projects too.)
3. *"Har task ke liye expensive model use karna zaroori nahi hai. Simple tasks cheaper models se bhi handle ho sakte hain."* (It isn't necessary to use an expensive model for every task. Simple tasks can be handled by cheaper models too.)

**Most Surprising Thing:** Individual developers at established companies often fund $20–$50/month of Claude API usage themselves before any centralized team billing exists.

**What It Changed in the Product:** Validated our **Lean Stack (<$50)** preset and honest `<$50/month` verdict (`ALREADY_EFFICIENT`) instead of pushing high-volume enterprise pitches onto lean developers, alongside clean per-line Markdown summaries teams can share internally.
