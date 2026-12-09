# FlowDay AI — Adaptive Daily Routine Companion

**FlowDay AI** is an energy-aware daily routine planner built for everyone—students, working professionals, and busy households. Instead of rigid timetables that fall apart the moment a meeting runs late or energy drops, FlowDay AI turns messy brain dumps into realistic schedules and **dynamically re-plans your day** when unexpected delays happen.

> Built for the **AI OpenBuild 2026** Hackathon.

---

## 🎯 The Problem & Who It Is For
* **Target Users:** Students balancing classes and exams, remote/office professionals, freelancers, and anyone managing daily household routines.
* **The Problem:** Traditional to-do lists and static calendars assume every day goes smoothly. When you wake up late, get stuck in traffic, or hit an afternoon energy slump, rigid schedules break—causing users to abandon their plan altogether.
* **Our Solution:** An adaptive AI companion that builds schedules around your current energy level and reshuffles priorities automatically when disruptions hit.

---

## ✨ Key Features
1. **Messy Brain-Dump to Structured Schedule:** Type raw thoughts, tasks, and constraints in plain English (e.g., *"Study 2 hrs, buy groceries, gym 45 mins, tired after 4 PM"*). FlowDay AI converts them into a color-coded, time-blocked timeline.
2. **Energy-Aware Task Placement:** Matches high-focus deep work to peak energy windows (**High / Medium / Low**) and places light errands or rest buffers during low-energy hours.
3. **"I Fell Behind" Dynamic Re-Planner:** Enter an unexpected delay or disruption (e.g., *"Lost 2 hours in the morning"* or *"Unexpected errand at 3 PM"*), and the AI compresses, reschedules, or defers non-urgent tasks while explaining **what changed and why**.
4. **Transparent AI Reasoning & Metrics:** Displays summary cards (**Total Focus Hours**, **Buffer Time**, **Feasibility Score**) alongside plain-English reasoning badges on every scheduled block.
5. **Graceful Overload & Constraint Detection:** If requested tasks exceed available waking hours, FlowDay AI triggers a clear **Capacity Overload Warning** and lists deferred items rather than generating an impossible schedule.
6. **1-Click Sample Presets:** Built-in demo scenarios (*Overloaded Student Day* and *Late Start Workday*) let anyone test the workflow immediately without typing.

---

## 🧠 How AI Is Used (Model & Representative I/O)
* **Model:** `Gemini 2.5 Flash` (via Google AI Studio / Gemini API)
* **Role of AI:** Acts as a constraint-aware scheduling and re-balancing engine using structured JSON output so every response reliably includes time slots, categories, energy tags, feasibility scores, and scheduling rationale.

### Representative Inputs & Outputs

| Test Scenario | User Input | AI Output Behavior |
| :--- | :--- | :--- |
| **1. Typical Day** | `"Finish DSA assignment 2 hrs, attend lecture at 11 AM, gym 45 mins, cook dinner, read 30 mins"` (Energy: **Medium**, Window: 9 AM – 9 PM) | Generates a balanced timeline placing the DSA assignment in the morning focus block, anchoring the fixed 11 AM lecture, adding meal/rest buffers, and scoring **~88% feasibility**. |
| **2. Dynamic Disruption** | Disruption: `"Woke up 2 hours late; starting at 11 AM instead of 9 AM"` | Preserves the fixed lecture, compresses flexible reading/errand blocks, shifts deep work to the next high-energy window, and outputs a **"What Changed"** summary. |
| **3. Vague / Confusing Input** | `"do some reading, maybe workout, rest, clean room"` (No durations specified) | Assigns sensible default time blocks (30–45 mins each) with transition buffers instead of failing or hallucinating fixed deadlines. |
| **4. Failure Case (Overload)** | 16 hours of mandatory tasks packed into a 6-hour available window | Flags an **Overload Warning Banner**, schedules highest-priority items within the 6-hour cap, and explicitly defers remaining tasks to tomorrow. |

---

## 🛠️ Tech Stack & Credits
* **Frontend:** React, TypeScript, Tailwind CSS
* **AI Model & Prototyping:** Google AI Studio (Build Mode) & **Gemini 2.5 Flash**
* **Hosting & Version Control:** Google AI Studio Public App & GitHub

### Attribution & Development Disclosure
* All application code, prompts, and UI components for **FlowDay AI** were created during the **AI OpenBuild (Nov–Dec 2026)** event window.
* Built using **Google AI Studio** for rapid web prototyping and **Gemini 2.5 Flash** for structured schedule generation and dynamic re-planning.

---

## 🧪 Testing & Known Limitations
* **How We Tested:** Verified schedule generation across standard daily routines, vague/unstructured inputs without durations, mid-day delay simulations, and extreme capacity overload inputs.
* **Known Limitations:**
  1. **No Two-Way Calendar Sync Yet:** Currently runs as a standalone interactive web session and does not read/write live events from Google Calendar or Outlook.
  2. **Single-Day Horizon:** Multi-day project dependencies must currently be broken down manually into daily tasks.
  3. **API Rate Limits:** Live generation depends on Gemini API free-tier quota limits; a walkthrough video is provided on Devpost as a fallback demonstration.

---

## 🚀 Running Locally (Optional)
If you wish to run the exported repository locally:


1. **Clone the repository:**
   ```bash
   git clone [https://github.com/anandrajyadav/FlowDay-AI.git]

   (https://github.com/anandrajyadav/FlowDay-AI.git)
   cd FlowDay-AI

   ## 👥 Team
* **Anand Raj Yadav** — Concept, AI Workflow & Prompt Architecture, Backend Integration
* **Shruti Ravindra Gaikwad** — Frontend UI/UX, Edge-Case Testing & Documentation
