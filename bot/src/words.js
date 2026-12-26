// Everything the bot asks and answers in tickets, applications and reviews.
const system = { id: "system", label: "Your system", pick: ["Windows 10 or 11", "Linux"] };
const version = { id: "version", label: "Your Minecraft version", pick: ["1.21.11", "1.21.1", "Another one"] };
const name = { id: "name", label: "Your name in FlipperEngine", hint: "Only the name. Never write your password here.", max: 40, optional: true };

export const TICKETS = {
   pay: { title: "Purchase & Payment", about: "Monthly, Lifetime, or a payment you made", icon: "💳", style: 1, ask: [
      { id: "about", label: "What is it about?", pick: ["The Monthly version", "The Lifetime version", "A payment I made", "Something else"] }, name,
      { id: "text", label: "What do you want to know?", long: true }] },
   key: { title: "Key & License", about: "Signing in, a new computer, your time", icon: "🔑", style: 2, ask: [
      { id: "about", label: "What is wrong?", pick: ["I cannot sign in", "I have a new computer", "I am still waiting to be let in", "My time ran out", "Something else"] }, name,
      { id: "text", label: "What do you see on the screen?", long: true }] },
   install: { title: "Install & Setup", about: "Download, open, inject: with a video", icon: "📥", style: 2, ask: [
      { id: "about", label: "Where are you stuck?", pick: ["The download", "The program does not open", "It does not find my game", "Inject says no", "The menu does not open", "Something else"] }, system, version,
      { id: "launcher", label: "Your launcher", max: 40, optional: true },
      { id: "text", label: "What happens, and what does it say?", hint: "The exact words of the message help the most.", long: true }] },
   refund: { title: "Refund", about: "Ask for your money back", icon: "↩️", style: 4, ask: [
      { id: "what", label: "What did you buy, and when?", max: 200 }, { ...name, optional: false },
      { id: "text", label: "Why do you want a refund?", hint: "Never write card numbers here.", long: true }] },
   bug: { title: "Not working / Bug", about: "Something in the client is broken", icon: "🐞", style: 2, ask: [
      { id: "part", label: "Which part is broken?", max: 100 }, version, system,
      { id: "text", label: "What happens?", long: true },
      { id: "again", label: "How can we make it happen again?", long: true, optional: true }] },
};

export const STAFF = [
   [
      { id: "q1", label: "What do we call you? Which languages?", max: 200 },
      { id: "q2", label: "Your time zone, and when are you online?", max: 200 },
      { id: "q3", label: "How do you know FlipperEngine?", long: true, max: 300 },
      { id: "q4", label: "Were you staff before? Where?", long: true, max: 300 },
      { id: "q5", label: "Why do you want to help here?", long: true, max: 350 },
   ],
   [
      { id: "q6", label: "Two members fight in the chat. What now?", long: true, max: 350 },
      { id: "q7", label: "Your friend breaks a rule. What now?", long: true, max: 350 },
      { id: "q8", label: "Somebody asks a member for a password", hint: "What do you do?", long: true, max: 350 },
      { id: "q9", label: "What do you know about Fabric?", hint: "Installing it, launchers, versions.", long: true, max: 300 },
      { id: "q10", label: "Anything else?", long: true, max: 300, optional: true },
   ],
];

export const REVIEW = [
   { id: "title", label: "Your review in a few words", max: 60 },
   { id: "text", label: "What do you want to say?", long: true, max: 900 },
   { id: "stars", label: "How many stars?", pick: ["⭐⭐⭐⭐⭐", "⭐⭐⭐⭐", "⭐⭐⭐", "⭐⭐", "⭐"] },
];

const STEPS = "**From the link to the menu**\n1. Ask the owner for your link and download the file for your system. The link works for a while only, so ask again if it is over.\n2. Unpack the whole file first: right click, **Extract All**. Do not open it from inside the zip.\n3. Open Minecraft **1.21.1** or **1.21.11** with **Fabric Loader** and wait for the title screen.\n4. Open **FlipperEngine.bat** (on Linux **./start.sh**). Choose a name and a password of 8 characters or more, then wait until the owner lets you in.\n5. Pick your game and press **Inject**. **Right Shift** opens the menu.";
const MORE = {
   "The program does not open": "**If nothing opens:** unpack everything into a normal folder and start it from there. Java is already inside, you do not need to install it.",
   "It does not find my game": "**If your game is not in the list:** it has to run already, be 1.21.1 or 1.21.11, and have Fabric Loader. If Minecraft runs as administrator, start FlipperEngine as administrator too.",
   "Inject says no": "**If Inject says no:** wait for the title screen and try again. If you loaded it before, close Minecraft, open it and inject again. The message in the window says what stopped it: copy it here.",
   "The menu does not open": "**If the menu does not open:** press **Right Shift**. Look in Options, Controls: no other key may use Right Shift.",
};
const KEY = {
   "I cannot sign in": "Check your name and your password. After too many wrong tries you have to wait **15 minutes**, then it works again.",
   "I have a new computer": "An account belongs to one computer. The owner can move yours: just wait here.",
   "I am still waiting to be let in": "The owner lets everybody in by hand. Your request is there, and this ticket reminds them.",
   "My time ran out": "The owner can give you more time. Wait here.",
};

/** What the bot answers by itself. A bug gets no answer: people look at those. */
export function help(kind, said) {
   if (kind === "install") return { text: [MORE[said.about], STEPS].filter(Boolean).join("\n\n"), video: true };
   if (kind === "key") return { text: `${KEY[said.about] || "The owner reads this and answers here."}\n\nNobody from FlipperEngine ever asks for your password. Do not write it here.` };
   if (kind === "pay") return { text: said.about === "A payment I made" ? "The owner checks it and answers here. Write when you paid, and never post card numbers." : "The paid versions are **not out yet**, and there are no prices yet. They will be posted in the server first.\n\nOnly the owner sells FlipperEngine. Anybody who offers you a copy in private is a scam." };
   if (kind === "refund") return { text: "The owner looks at every refund and answers here. Never post card numbers or passwords." };
   return null;
}
