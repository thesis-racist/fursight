---
description: The user manual for FurSight, the pet-care app for dog and cat owners.
---

# FurSight User Manual

{% file src=".gitbook/assets/FurSight-User-Manual.pdf" %}
Printable copy (PDF, 26 pages)
{% endfile %}

## 1. About FurSight

FurSight is an Android app that helps owners of dogs and cats keep track of each pet's daily health, vet care and records in one place.

With FurSight you can:

- Keep a profile for every dog and cat you own.
- Log quick daily checks: appetite, stool, energy, mood and weight.
- See each pet's health state at a glance, in one colour and one label.
- Keep a Care Passport of vaccines, deworming, illnesses, checkups, medication and special conditions.
- Schedule care dates and get reminders in the app and on your phone.
- Ask FurSight AI (Furi) general pet-care questions.
- Get Furi's review of a pet's recent check-ins and records, with a suggested next step you can track.
- Find veterinary clinics near you on a map.

### What you need

| Item | Requirement |
| --- | --- |
| Phone | Android 7.0 or newer |
| Internet | Wi-Fi or mobile data. The app shows an offline banner when there is no connection. |
| Account | An email address, or a Google account |
| Optional permissions | Notifications, Location (for Find a vet), Camera (for pet and record photos) |

**Important:** FurSight gives general pet-care information. It is not a diagnosis and does not replace a veterinarian. If your pet looks seriously unwell, contact a vet right away.

## 2. Getting started

Setting up takes about two minutes: allow the permissions you want, create an account, and confirm your email with a 6-digit code.

### 2.1 First launch and permissions

The first time you open FurSight, Android asks for three permissions. You can allow or deny each one; nothing in the app is locked by your answer.

| Permission | Used for | If you deny it |
| --- | --- | --- |
| Notifications (Android 13+) | Care and daily-check reminders on your phone | Reminders still appear in the in-app inbox |
| Location | Finding vet clinics near you | Find a vet asks again when you open it |
| Camera | Taking pet photos and record photos | Take photo asks again when you use it; you can still pick from the gallery |

You can change these later in **Profile > Phone permissions**.

### 2.2 Create an account

1. On the welcome screen, swipe through the three intro pages and tap **Create account**.
2. Enter your **Email**, a **Password** and **Confirm password**. The password must be at least 8 characters. The strength meter (Weak, Moderate, Strong) is advice only.
3. Tap **Create account**.
4. Open your email, find the 6-digit code, type it in the **Verify your email** screen and tap **Verify**.

The code expires after 15 minutes. If it does not arrive, wait for the 60-second countdown and tap **Resend code**. If you already have an account with that email, follow the hint **Didn't get a code? Try logging in.**

You can also tap **Continue with Google** to sign up or sign in with a Google account, with no password or code needed.

### 2.3 Sign in

1. On the welcome screen, tap **I already have an account**.
2. Enter your **Email** and **Password**.
3. Tick **Remember me** only if you want to stay signed in on this phone. It is off by default.
4. Tap **Login**.

If you ticked Remember me before, FurSight opens on a **Welcome back** screen that lists the saved profile. Tap the profile to sign in, tap the X to remove it from this phone (your account and data are not affected), or tap **Use another account**.

### 2.4 Forgot your password

1. On the login screen, tap **Forgot Password?**
2. Enter your email and tap **Send Reset Code**.
3. Type the 6-digit code from your email.
4. Enter and confirm a new password, then tap **Reset Password**.

For your privacy, the app shows the same message whether or not the email has an account.

### 2.5 Terms, privacy and automatic Furi assessments

The first time you sign in, FurSight asks for two things before it opens Home.

1. **Terms and Privacy.** Open **Terms and Conditions**, **Your pet records** or **Furi AI is optional** to read each one, then tap **Agree and continue**. **Decline and sign out** signs you out.
2. **Automatic Furi assessments.** Choose **Enable automatic assessments** to let Furi review a pet's records whenever they change, or **Not now** to skip it. If you enable it, Furi sends the pet's profile, recent logs, Care Passport history and the conditions you share with AI to its AI provider to suggest a next step.

Your choice applies to the whole account. To change it later, open **Profile > Preferences > Terms and Privacy** and use the **Automatic Furi assessments** switch. Turning it on asks you to confirm first. Turning it off stops automatic reviews, and you can still ask Furi for a review yourself (section 7.4).

## 3. Home screen tour

Home shows every pet's health state and today's to-do list on one screen. It is the first screen after you sign in.

### 3.1 What is on Home

| Area | What it shows | What tapping does |
| --- | --- | --- |
| Profile picture (top left) | Your avatar and the greeting "Hi, \[name\]!" | Opens Profile and settings |
| Care streak (flame, top right) | Days in a row that every pet had at least 2 of 3 daily checks. Shows "Start" when there is no streak yet. | Display only |
| Bell (top right) | Number of unread notifications | Opens the notification inbox |
| Pet cards | One photo card per pet. Swipe left or right to see another pet. | Opens that pet's profile |
| View all | Link beside the pet cards | Opens the list of all pets, with search and a state filter |
| Furi's recommendation | Furi's suggested next step for the pet that most needs attention, shown below the pet cards when a review is ready | Opens that pet's profile |
| Reminders | Today's care tasks, ranked by importance | Takes you to the place where you can act on it |
| Ask FurSight AI | Card at the bottom of Home | Opens the AI chat |

### 3.2 Reading a pet card

Each card is the pet's photo with a slim strip at the bottom. The whole card is one button.

- **State and colour:** the pet's current health state, for example "Doing well" or "Observe". Section 6 explains every state.
- **Name, breed and age.**
- **One brief line:** the most important thing right now. Examples: "Stool is a little off", "Weight looks high", "Daily checks to do", "All checks done today".
- **Three small marks:** today's appetite, stool and energy. Each mark shows done, off, or missing.

Pets that need the most attention come first. A pet in "Contact your vet" always appears before a pet that is "Doing great".

### 3.3 Reminders

Reminders only point you to the right place. You do not log from the Reminders list itself.

| Reminder | Example | Tapping opens |
| --- | --- | --- |
| Logged concern | "Cardo's stool is a little off" | Home scrolls up and shows that pet's card |
| Concern follow-up (last day) | "Is Leo's stool back to normal?" | That pet's profile, to log again |
| Overdue care date | "Overdue 2 days" | The Calendar |
| Care due today or within 7 days | "Due today", "Coming up" | The Calendar |
| Daily checks | "Log Maya's daily checks" | That pet's profile |

When two or more pets still need daily checks, they are grouped into one row, "Daily checks · N pets left". Tap **Show each pet** to expand it. When nothing is pending, the list reads "All caught up. Great day for your pets!"

### 3.4 Bottom tabs

| Tab | Purpose |
| --- | --- |
| Home | Pet care at a glance |
| Calendar | Care dates, notes and log history by day |
| Pets | Add, edit and remove pet profiles |
| Vets | Nearby veterinary clinics on a map |

The phone's Back button returns to Home from Profile, Notifications, FurSight AI, View all and the Care Passport.

## 4. Managing pets

Pet profiles are added, edited and removed in the **Pets** tab. FurSight supports dogs and cats.

### 4.1 Add a pet

1. Open the **Pets** tab and tap **+** (Add pet). On an empty Home screen you can also tap **Add pet**.
2. Tap **Add pet photo** and choose **Take photo** or **Choose from gallery**. A photo is optional.
3. Fill in the form (see the table below).
4. Tap **Save pet**.

| Field | Notes |
| --- | --- |
| Pet type | Dog or Cat |
| Name | Required |
| Breed | Start typing to see suggestions. You can also type any breed, such as Aspin or Puspin. |
| Sex | Male or Female |
| Birth date | Tap **Select date**. Used to show the pet's age. |
| Reproductive status | Intact is always available. Male pets can be Neutered; female pets can be Spayed. The option that does not fit is greyed out. |
| Weight (kg) | Optional. Must be above zero. |

Photos are resized on your phone before upload, and location data inside the photo is removed.

### 4.2 Edit a pet

1. In the **Pets** tab, tap the options button on the pet's card.
2. Tap **Edit pet**.
3. Change the details and tap **Save**.

If you leave the form with unsaved changes, FurSight asks "Leave pet editor?" Tap **Stay** to keep editing.

### 4.3 Remove a pet

1. In the **Pets** tab, tap the options button on the pet's card.
2. Tap **Remove pet**, then confirm with **Remove**.

**Warning:** removing a pet also removes its logs and records. This cannot be undone.

### 4.4 Finding a pet

Use **Search pets**, the **All / Dogs / Cats** filter, and the **List view / Grid view** switch at the top of the Pets tab.

## 5. Daily checks and Quick Logs

A daily check is three quick answers about your pet: appetite, stool and energy. It takes under a minute and drives the pet's health state.

### 5.1 Log a daily check

1. On Home, tap the pet's card to open its profile.
2. Tap **Log an update**.
3. Tap **Daily check** ("Appetite, stool and energy in one go").
4. For each question, swipe through the cards and tap the one that fits. Nothing is chosen for you in advance.
5. Tap **Next** to move on, then **Save** on the last step.

The Daily check only asks for the checks still missing today. If appetite is already logged, it asks for stool and energy only.

### 5.2 Choices for each check

Choices appear in this order. Each picker opens on Normal, and nothing is chosen until you swipe or tap.

| Check | Choices |
| --- | --- |
| Appetite | Excellent, Very good, Normal, Low, Very poor |
| Stool | Normal, Soft, Hard, Loose, Mucus present, Diarrhea, Blood present |
| Energy and mood | Happy, Energetic, Anxious, Sad, Angry, Tired |

### 5.3 Log one thing at a time

**Log an update** also lets you log a single item:

| Option | What it records |
| --- | --- |
| Appetite | Meals and intake |
| Stool | Condition and changes |
| Energy | Mood and activity |
| Weight | Current weight in kilograms, for example 4.6 |
| Vaccines & deworming | Opens the Care Passport (section 8) |

Every log can carry an **Optional note**. A snackbar confirms each save, for example "Daily check saved for Maya".

### 5.4 Log history

The pet profile lists every update as a timeline, newest first, grouped by Today, Yesterday and date.

- **Search:** tap **Search logs** and type a note or a log type.
- **Filter:** tap **Filter** to narrow by **When** (Any time, Past 7 days, Past 30 days), **Log type** (Appetite, Stool, Energy, Weight, Vaccine, Deworming, Notes) or **Browse by month**. Tap **Reset** to clear.
- **Edit a log:** show the log's actions and tap **Edit log**, choose the corrected value, then **Save changes**.
- **Delete a log:** show the log's actions and tap **Delete log**, then confirm **Delete**.

Logs also appear in the Calendar on the day they were saved.

## 6. Pet health states

Every pet has exactly one health state, shown as one label and one colour everywhere in the app. It is worked out from the daily checks of the last 14 days.

### 6.1 The eight states

| State | Colour | What it means | What to do |
| --- | --- | --- | --- |
| Doing great | Green | Recent checks are consistently good | Keep logging daily |
| Doing well | Lime | Checks are normal overall | Keep logging daily |
| Drifting | Yellow | Still fine, but slipping over several days | Watch the next few days |
| Observe | Amber | Something is a little off, such as one loose stool or a low appetite | Log again tomorrow and keep an eye on it |
| Needs a closer look | Orange | Checks have stayed off for several days | Review the logs; consider calling your vet if it continues |
| Contact your vet | Red | A serious sign was logged | Contact a veterinarian |
| Recovering | Blue | Improving after a difficult period | Keep logging to confirm the recovery |
| Quiet | Grey | No daily checks for 4 or more days | Log a daily check; grey means unknown, not fine |

### 6.2 How a concern is raised

One off day is not treated as an emergency. A single abnormal log raises **Observe** (amber), and the card names what is off, for example "Cardo's stool is a little off".

The state becomes **Contact your vet** (red) only when one of these is logged:

- Blood in the stool.
- The same serious sign (diarrhea, very poor appetite, or tiredness) on another day within 2 days.
- Two severe signs at the same time.

### 6.3 How a concern clears

- A concern stays for 3 days: the day it was logged and the 2 days after.
- A newer normal log of the same check clears it sooner. For example, a normal stool log clears a loose-stool concern.
- On the concern's last day, Reminders asks a follow-up question such as "Is Leo's stool back to normal?"
- After a serious day, the state improves step by step over the following days. It does not jump straight back to green.

### 6.4 Weight

A weight outside the usual range for the breed is mentioned on the pet card ("Weight looks high" or "Weight looks low") and in Reminders. It never changes the health state on its own.

### 6.5 Limits of the health state

The state reflects only what you log. It is a prompt to pay attention, not a medical diagnosis. If your pet seems unwell, contact a vet even when the app shows green.

## 7. Pet profile and scheduled care

The pet profile is one pet's full page: its state, its shortcuts, and its complete log history. Open it by tapping the pet's card on Home.

### 7.1 What is on the pet profile

| Area | What it does |
| --- | --- |
| Photo and name | Shows the pet's photo, type, breed, age and sex |
| Furi's recommendation | Shows the pet's health state, what Furi noticed, and its suggested next step. Its button reads **Log update** or **Log follow-up**. |
| Furi's review | **Get Furi assessment**, **Refresh Furi assessment** or **Review with Furi** (section 7.4) |
| Your follow-up | Tracks a next step you chose to follow (section 7.5) |
| Passport | Opens the Care Passport (section 8) |
| Care dates | Opens the Calendar filtered to this pet (section 9) |
| Ask AI | Opens FurSight AI focused on this pet (section 10) |
| Log tabs | **All**, **Daily care** and **Medical** switch which logs are listed |
| Timeline | Every saved update, newest first |
| Profile details | Species, birth date and deworming status. Tap to expand. |
| Log an update | Button fixed at the bottom of the screen (section 5) |

### 7.2 Following up on a concern

When a log raised a concern, that log is highlighted in the timeline.

1. Tap **Log follow-up** or **Log update** in Furi's recommendation, or **Review** on the highlighted log.
2. Log how the pet is doing now.
3. The original log is marked **Resolved**, and you can tap it to view the follow-up.

### 7.3 Updating a scheduled care date

When a care date is due today or overdue, the recommendation's button opens the scheduled care. Tap it to open **Update scheduled care** and pick one of three choices.

| Choice | When to use it | What you enter | Button |
| --- | --- | --- | --- |
| Completed | The care was done | A note on what happened | **Save completed care** |
| Not done | It did not happen | Why, and a new date | **Save & reschedule** |
| Remove from schedule | It is no longer needed | Nothing | **Remove** |

Removing always asks "Remove this scheduled care?" Tap **Keep it** to cancel. After removal, a snackbar offers **Undo** for a few seconds.

The change shows on Home, the pet profile and the Calendar at the same time.

### 7.4 Ask Furi for a review

Furi can review one pet's recent check-ins, Care Passport history and the conditions you share with AI, and suggest a next step.

1. Open the pet profile and tap **Get Furi assessment**.
2. Read the message "Ask Furi about \[pet name\]?" and tap **Ask Furi**.
3. Wait while "Furi is reviewing \[pet name\]'s care" shows. Furi's recommendation then appears at the top of the profile.

If you enabled automatic assessments (section 2.5), Furi reviews a pet by itself whenever its logs, care dates or Care Passport change. After records change, the profile may show **Review with Furi** and the earlier result as **Previous assessment** until Furi has reviewed the new records. If a review fails, the profile shows the reason and **Try Furi again**.

When Furi sees a serious sign, its recommendation tells you to seek immediate veterinary care. Furi gives general information and never a diagnosis.

### 7.5 Track a next step

When Furi suggests a next step, you can follow how your pet does.

1. On the pet profile, find the **Your follow-up** card and tap **Track this next step**.
2. Tap **Start tracking** to confirm.
3. When the card asks, tap **Log follow-up** and record a new check.

The card shows how it is going: **Waiting for a follow-up**, **Follow-up recorded**, **Some improvement**, **Improving in follow-up logs** or **Concern still showing**, with the days logged and the date of the last follow-up. If the pet needs care now, the card says **Tracking paused while your pet needs care** and the state **Contact your vet** applies.

Tap the three dots on the card to choose **Mark complete** or **Stop tracking**. Your follow-up logs stay in the pet's history either way.

## 8. Care Passport

The Care Passport is each pet's medical record book, copied from what your veterinarian gave you. FurSight records dates and details; it never guesses a schedule or suggests a medicine.

To open it, go to the pet profile and tap **Passport**. You can also reach it from **Log an update > Vaccines & deworming**.

### 8.1 The four tabs

| Tab | What it holds |
| --- | --- |
| Vaccines | One entry per vaccine, with dose history and the next date from your vet |
| Deworming | Treatment history and the next date from your vet |
| History | Illnesses, checkups, medication, lab results and surgeries |
| Conditions | Allergies, long-term conditions, diet needs and handling notes |

### 8.2 Add a vaccine record

1. Open the **Vaccines** tab. Use the **All / To review / Recorded** filter if the list is long.
2. Tap a vaccine, or **Other vaccine** for one that is not listed, then tap **Add record**.
3. Enter the **Date given**. Add the **Next date advised by vet** only if your vet gave one.
4. Optionally add the expiry date, clinic or hospital, administering veterinarian, PRC No. and notes, as written on the vaccination card.
5. Tap **Save record**.

Open a vaccine to see a **Vaccine guide** card. It shows the vaccine's category, such as **Core protection**, a short summary, and **Read WSAVA guidance**, which opens the World Small Animal Veterinary Association vaccination guidance in your browser. If the guide cannot be loaded, FurSight shows the basic vaccine list and **Reload vaccine guide**. The guide is general. Your veterinarian decides the schedule.

Each vaccine shows one status: **Recorded**, **Date to review** (the next date has arrived), **Discuss with vet**, or **No record yet**. "No record yet" does not mean the pet is unvaccinated; it means nothing has been entered in FurSight.

### 8.3 Add a deworming record

1. Open the **Deworming** tab and tap the add button.
2. Enter the date administered and, if you know it, the treatment or product.
3. Add the **Next date advised by vet** only when advised, then tap **Save record**.

### 8.4 Add to health history

1. Open the **History** tab and tap **Add illness, checkup or medicine**.
2. Choose the record type and fill in the details.
3. Tap **Save to history**.

| Type | Main details | Status |
| --- | --- | --- |
| Illness | Illness or problem, when it started, symptoms and treatment | Ongoing or Recovered |
| Checkup | Reason, date, findings and vet's advice | None |
| Medication | Medicine name, start date, instructions as prescribed by your vet | Still taking or Finished |
| Lab result | Test name, date, results | None |
| Surgery | Operation, date, details and recovery notes | None |

A **Next checkup** date appears in Home Reminders and the Calendar. Use the **Ongoing now** filter to see only illnesses and medication still in progress.

**Photos:** after saving a record, open it and add a photo of the lab result, prescription or vet note. Photos are private to your account.

### 8.5 Add a special condition

1. Open the **Conditions** tab and tap **Add allergy or condition**.
2. Choose the **Type**: Allergy, Chronic condition, Diet need, Mobility, Behaviour & handling, or Other.
3. Enter the **Name**, and optionally the **Severity** (Mild, Moderate, Severe), **Since** date, **Keep away from** list and notes.
4. Leave **Share with FurSight AI** on if you want the AI to take it into account, for example to avoid a food the pet is allergic to.
5. Tap **Save condition**.

When a condition no longer applies, turn off **Still active** instead of deleting it. It stays on record.

### 8.6 Edit or delete a record

Open the record and tap **Edit**, or tap **Delete** and confirm. Deleting a vaccine or deworming record also deletes its linked log.

## 9. Calendar

The Calendar shows every care date, note and health log by day, for one pet or for all of them. Open it from the **Calendar** tab.

### 9.1 Reading the Calendar

- Tap a day to see what is planned and what was logged on it. An empty day reads "Nothing planned for this day."
- Use the arrows beside the month name to change month. Tap **Today** to jump back.
- Filter by pet with the chips: **All pets**, **Dogs**, **Cats**, or one pet. The **Care dates** button on a pet profile opens the Calendar already filtered to that pet.
- Care dates are labelled **Due today** or **Past due** when they need attention.

### 9.2 Add a care date

1. Tap **Add care date or note**.
2. Choose **Care date**.
3. Pick the **Pet**, the date and the time. New entries default to 9:00 AM.
4. Type **What needs to happen?**, for example "Vaccine booster".
5. Choose **Care reminder** or **Vet visit**, and add details if you wish.
6. Tap **Save care date**.

The date then appears on Home Reminders, on the pet profile and in your reminders. FurSight uses the date you choose and does not guess a medical schedule.

### 9.3 Add a note

1. Tap **Add care date or note** and choose **Note**.
2. Pick the pet, date and time, type the note, and tap **Save note**.

### 9.4 Edit or remove a care date

1. Tap the care date's edit or remove button on the day's list.
2. To edit, change the title, date or time and tap **Save changes**.
3. To remove, confirm in the dialog.

| What you remove | What happens |
| --- | --- |
| A date that comes from a Care Passport record (vaccine, deworming, or a record with photos) | Only the date is taken off the schedule. The Care Passport record stays. |
| Any other care date | The care date is deleted and cannot be restored. |

## 10. FurSight AI (Furi)

FurSight AI, nicknamed Furi, answers pet-care questions in plain text, using your pets' logs and records when you choose to share them. It gives general information and never a diagnosis.

### 10.1 Open the chat

- On Home, tap the **Ask FurSight AI** card.
- On a pet profile, tap **Ask AI** to start a chat already focused on that pet.

### 10.2 Ask a question

1. Type your question in the message box, or tap one of the **Suggested questions**.
2. Tap **Send**.

To ask about one pet, open its profile and tap **Ask AI**, or name the pet in your question.

Each reply is labelled with its scope: **General guidance**, or **About \[pet name\]** when the chat was opened from a pet's profile or a pet was named in the question.

| Scope | What Furi uses | Best for |
| --- | --- | --- |
| General (no pet named) | A brief overview of all your pets: state, shared conditions, ongoing illness or medication, next care dates | General care questions |
| One pet (named, or Ask AI from its profile) | That pet's profile, Care Passport records, shared conditions, recent logs and health state | Questions about one pet's situation |

### 10.3 Good questions to ask

- "Summarize Maya's recent health logs."
- "What warning signs mean I should contact a vet?"
- "How should I prepare for a veterinary visit?"
- "What daily care is helpful for a cat?"

### 10.4 Rate a reply

Under each reply you can tap thumbs-up, thumbs-down, or copy.

- Thumbs-up shows "Thanks for the feedback".
- Thumbs-down asks "What went wrong?" with optional reasons: Not accurate, Not about my pet, Too long, Not helpful.

### 10.5 Chat history

- Tap **New chat** in the top bar to start a fresh conversation.
- Tap **Chat history**, just under the FurSight AI title, to see saved chats, grouped by date.
- Search by title, reply text or pet name, or filter by pet.
- Use a conversation's options to **Rename** or **Delete** it.

### 10.6 Ask for the nearest vet

Ask for a clinic in plain words, such as "Where is the nearest vet?" or "Find a vet near me". FurSight answers with a **FurSight Vet Finder** card instead of a chat reply. It lists nearby clinics with their distance and says which one is closest. Tap **View on map** to open the Vets tab.

If location is off or not allowed, the card says "Allow location access in Vet Finder to see clinics near you." and offers **Open Vet Finder**. If your position cannot be found, it says "FurSight couldn't determine your location." If the lookup fails, it says "Nearby clinic results are temporarily unavailable."

A question that also describes symptoms, such as a cough or bleeding, goes to Furi as a normal question, so the safety guidance still applies. For an emergency, call a clinic straight away. Call ahead to confirm hours and services.

### 10.7 Limits

- Chat is text only. You cannot attach photos or files.
- A question can be up to 4,000 characters.
- There is an hourly limit on the number of questions.
- Furi needs an internet connection. Without one it shows "Can't reach FurSight AI. Check your connection and try again."
- Health answers end with a reminder that the reply is general information, not a diagnosis. For anything urgent, contact a veterinarian.

## 11. Find a vet

The **Vets** tab shows veterinary clinics near your current location, on a map and in a list.

### 11.1 Find nearby clinics

1. Open the **Vets** tab.
2. If asked, tap **Use location** and allow the Location permission.
3. Wait for "Finding clinics…" to finish. Clinics appear as pins on the map and as cards in the **Nearby clinics** list.
4. Tap a clinic card to see its name, address and distance.
5. Tap **Directions** to open the route in your maps app.

### 11.2 Narrow the results

| Control | Options |
| --- | --- |
| Search nearby clinics | Type part of a clinic's name |
| Distance | Within 2 km, 5 km, 10 km or 20 km |
| Order | Nearest first, or Name A–Z |
| Recenter | Moves the map back to your location |

### 11.3 If no clinics appear

| Message | What to do |
| --- | --- |
| "Location is turned off on this phone." | Turn on Location in the phone's quick settings, then return to the app |
| "We couldn't find your location yet." | Move near a window or outdoors and tap **Try again** |
| "No clinics found in this area." | Choose a wider distance |
| "Nearby clinics could not be loaded." | Check your internet connection and tap **Try again** |

The app does not show whether a clinic is open or closed. Call the clinic before you travel. FurSight does not save your location or your searches.

## 12. Notifications and reminders

FurSight reminds you in two places: the in-app inbox, which keeps every reminder, and phone notifications, which are limited so they do not become noise.

### 12.1 The notification inbox

Tap the **bell** on Home to open the inbox. The number on the bell is your unread count.

| Part | What it does |
| --- | --- |
| Care streak card | Shows your current streak and which pets still need checks today |
| Filters | **All**, **Unread**, **Care**, **Account** |
| Groups | Today, Yesterday, This week, Earlier |
| Mark all as read | Clears the unread count in one tap |

- **Tap a daily check-in** to open that pet's profile and log.
- **Tap a care date** to open the Calendar on that pet and that day.
- **Swipe left** on a notification to remove it.
- Three or more daily check-ins sent close together are bundled into one row, "Daily check-ins · N pets". Tap **Show each pet** to expand it.

The inbox holds your newest 100 notifications.

### 12.2 Phone notifications

| Type | When it is sent |
| --- | --- |
| Daily check-in | Morning and evening, when a pet still has checks missing |
| Care date | On the due day, close to the time you set in the Calendar |
| Care streak | In place of the daily check-in wording when you have a streak to keep |
| Account security | Right after your password is changed |

- Each phone receives at most one ordinary care reminder per day, between 9:00 AM and 7:00 PM. Scheduled medical care takes priority over check-ins.
- Every due item still appears in the inbox, even when it was not sent to the phone.
- Password alerts are not limited by the daily quota or the time window.

### 12.3 Turn notifications on or off

1. Tap your profile picture on Home.
2. Under **Preferences**, switch **Notifications** on or off. **Reminder Alerts** controls pet-care and vaccine reminders.
3. If the phone blocks notifications, switching on opens the phone's notification settings for FurSight. Allow them there and return.

The **Notifications** switch shows on only when both the app setting and the phone allow notifications.

## 13. Profile and settings

Profile Settings holds your account details, the app's look, notification switches and phone permissions. Open it by tapping your profile picture at the top left of Home.

Every change saves by itself. There is no Save button.

| Section | Setting | What it does |
| --- | --- | --- |
| Profile photo | Upload photo | Sets your avatar. Saves at once. |
| Account | Display Name | The name in the Home greeting. Saves when you leave the field or go back. A blank name is ignored. |
| Account | Signed-in Account | Shows the email you are signed in with |
| Account | Change Password | Enter the current password and a new one (at least 8 characters) |
| Account | Add Password for Email Login | For Google accounts: adds a password so you can also sign in with email |
| Appearance | Light, Dark, System | Changes the app theme. System follows the phone. |
| Preferences | Notifications | Master switch for reminders and updates |
| Preferences | Reminder Alerts | Pet-care and vaccine reminders |
| Preferences | AI Quick Suggestions | Shows or hides suggested questions in the AI chat. Saved on this phone only. |
| Preferences | Terms and Privacy | Read the terms and turn **Automatic Furi assessments** on or off (section 2.5) |
| Phone permissions | Camera | Shows whether FurSight may take photos |
| Phone permissions | Location | Shows whether FurSight may find vets near you |
| Actions | Sign Out | Signs out and clears the saved session on this phone |
| Actions | Delete Account | Permanently deletes the account (see 13.2) |

### 13.1 Phone permissions

The Camera and Location switches show what the phone currently allows.

- Switching one **on** asks Android for the permission, or opens FurSight's app settings if Android will not ask again.
- Switching one **off** opens FurSight's app settings, because only you can take a permission back, from the phone's settings.

### 13.2 Delete your account

1. In Profile Settings, tap **Delete Account**.
2. Type **DELETE** exactly, in capital letters.
3. Tap **Delete Permanently**.

**Warning:** this permanently deletes your account along with every pet, health log, medical record, photo and chat history saved under it. There is no grace period and it cannot be undone.

Account deletion needs an internet connection. If it fails, nothing is deleted; try again when you are online.

## 14. Privacy and safety

Your pet data belongs to your account only: no other user can read it, and you can delete all of it at any time.

### 14.1 What FurSight stores

| Data | Where it is kept | Who can see it |
| --- | --- | --- |
| Pet profiles, health logs, Care Passport records, care dates | Your account in the cloud | Only you |
| Record photos (lab results, prescriptions) | A private storage area | Only you |
| Saved AI conversations and your ratings | Your account in the cloud | Only you |
| Sign-in session | Encrypted on the phone, and only if you ticked **Remember me** | Only this phone |
| Theme and suggestion preferences | On this phone | Only this phone |
| Your location and clinic searches | Not stored | No one |

Photos are stripped of embedded details such as GPS location before upload. The app is excluded from phone backups, so your data is not copied into a cloud backup or to a new phone by the system.

### 14.2 What FurSight AI receives

| Sent to the AI | Never sent to the AI |
| --- | --- |
| Profiles of the pets in the chat | Pet photos |
| Their Care Passport records (title, type, dates, clinic, notes, status) | Record photos and other attachments |
| Active conditions with **Share with FurSight AI** on (name, type, severity, avoid list) | Notes written on a condition |
| Recent health logs and the health state | Conditions you switched sharing off for |
| Recent messages of the same chat | Your password or sign-in details |

Furi's reviews (section 7.4) send the same kinds of information for one pet: its profile, recent check-ins, Care Passport history and the conditions you share. Automatic reviews run only if you enabled them (section 2.5).

To keep a condition private from the AI, open it in the Care Passport and turn off **Share with FurSight AI**.

### 14.3 Staying safe

- **Remember me** is off by default. Leave it off on a shared phone.
- Use **Sign Out** in Profile Settings when you lend your phone.
- A password change always produces an account notification. If you did not change it, reset your password at once.
- Sign-in and password-reset messages never reveal whether an email is registered.

### 14.4 Medical disclaimer

FurSight and FurSight AI provide general pet-care information. They do not diagnose, prescribe or replace an examination by a licensed veterinarian. Vaccine, deworming and medication details in the app are only what you copied from your vet's records.

## 15. Troubleshooting and common questions

Most problems come from one of three causes: no internet connection, a permission that is switched off, or an expired code.

### 15.1 Signing in

| Problem | What to do |
| --- | --- |
| "Incorrect email or password." | Check both and try again, or use **Forgot Password?** |
| The verification code did not arrive | Check the spam folder, wait for the 60-second countdown, then tap **Resend code** |
| "That code is incorrect or has expired." | Codes last 15 minutes. Request a new one. |
| "Your email hasn't been verified yet." | Enter the 6-digit code sent to your email, or resend it |
| "Too many attempts." | Wait a moment before trying again |
| "No internet connection." | Turn on Wi-Fi or mobile data and try again |
| Google sign-in does not continue | Check the connection, or sign in with email and password instead |
| I have to sign in every time | Tick **Remember me** on the login screen |

### 15.2 Using the app

| Problem | What to do |
| --- | --- |
| An offline banner is showing | Reconnect to the internet. Changes cannot be saved while offline. |
| Save is greyed out on a daily check | Swipe to a card and tap it. Nothing is pre-chosen. |
| A pet shows "Quiet" in grey | No daily check for 4 or more days. Log one to bring the state back. |
| A pet still shows "Observe" after it got better | Log a new normal check of the same kind, or wait for the 3-day window to end |
| A care date is still on Home after the visit | Open the pet profile, tap **Update care** and choose **Completed** |
| A removed care date should come back | Tap **Undo** on the snackbar right away, or add it again in the Calendar |
| Take photo does nothing | Allow Camera in **Profile > Phone permissions** |
| Breed suggestions are missing | Type the breed yourself. The field accepts any text. |
| No phone notifications | Check **Profile > Preferences > Notifications** and the phone's notification settings for FurSight |
| Only one care notification arrived today | This is intended. The rest are in the in-app inbox. |
| Vets shows no clinics | See section 11.3 |
| FurSight AI did not answer | Check the connection and send the question again |

### 15.3 Common questions

**Can I use FurSight for pets other than dogs and cats?** No. Pet types are Dog and Cat only.

**Can two people share one pet's records?** Not at present. Each account sees only its own pets.

**Does the health state replace a vet check?** No. It reflects only what you log and is a prompt to pay attention.

**Can FurSight AI read my photos?** No. Chat is text only, and photos are never sent to the AI.

**What happens to my data if I uninstall the app?** Your account and data stay in the cloud. Sign in again after reinstalling. To erase everything, use **Delete Account** first.

**Can I recover a deleted account or pet?** No. Both deletions are permanent.

## 16. Quick reference

Every common task and the shortest way to reach it.

| I want to... | Go to | Section |
| --- | --- | --- |
| Create an account | Welcome screen > **Create account** | 2.2 |
| Reset my password | Login screen > **Forgot Password?** | 2.4 |
| Add a pet | **Pets** tab > **+** | 4.1 |
| Edit or remove a pet | **Pets** tab > pet card options | 4.2, 4.3 |
| Log today's daily check | Home > pet card > **Log an update** > **Daily check** | 5.1 |
| Log a weight | Home > pet card > **Log an update** > **Weight** | 5.3 |
| Fix or delete a log | Pet profile > timeline > log actions | 5.4 |
| See what a state colour means | State table | 6.1 |
| Mark scheduled care as done | Pet profile > **Update care** > **Completed** | 7.3 |
| Record a vaccine or deworming | Pet profile > **Passport** > Vaccines or Deworming | 8.2, 8.3 |
| Record an illness, checkup or medicine | Pet profile > **Passport** > **History** | 8.4 |
| Record an allergy | Pet profile > **Passport** > **Conditions** | 8.5 |
| Schedule a vet visit | **Calendar** tab > **Add care date or note** | 9.2 |
| Ask Furi to review a pet | Pet profile > **Get Furi assessment** | 7.4 |
| Track Furi's next step | Pet profile > **Your follow-up** > **Track this next step** | 7.5 |
| Ask a pet-care question | Home > **Ask FurSight AI** | 10 |
| Ask for the nearest vet | **Ask FurSight AI** > "Where is the nearest vet?" | 10.6 |
| Turn automatic Furi assessments on or off | Profile picture > **Preferences** > **Terms and Privacy** | 2.5 |
| Find a nearby clinic | **Vets** tab | 11 |
| Read my reminders | Home > bell | 12.1 |
| Change the theme | Profile picture > **Appearance** | 13 |
| Turn notifications on or off | Profile picture > **Preferences** | 12.3 |
| Sign out | Profile picture > **Sign Out** | 13 |
| Delete my account | Profile picture > **Delete Account** | 13.2 |
