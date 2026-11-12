const express = require("express");
const mongoose = require("mongoose");
const amqp = require("amqplib");
const swaggerUi = require("swagger-ui-express");
const openapi = require("./openapi");

const PORT = process.env.PORT || 8083;
const MONGO_URL = process.env.MONGO_URL || "mongodb://localhost:27017/notificationsdb";
const RABBIT_URL = process.env.RABBIT_URL || "amqp://guest:guest@localhost:5672";

const EXCHANGE = "library.events";   // même nom que dans loan-service
const QUEUE = "notification.queue";

// ---------- Modèle MongoDB ----------
const Notification = mongoose.model("Notification", new mongoose.Schema({
  type: String,        // ex. loan.created
  message: String,     // texte lisible
  payload: Object,     // événement brut
  createdAt: { type: Date, default: Date.now },
}));

function buildMessage(routingKey, e) {
  switch (routingKey) {
    case "loan.created":
      return `${e.borrowerName} a emprunté « ${e.bookTitle} ».`;
    case "loan.returned":
      return `${e.borrowerName} a rendu « ${e.bookTitle} ».`;
    case "book.out-of-stock":
      return `« ${e.bookTitle} » n'a plus d'exemplaire disponible.`;
    default:
      return `Événement ${routingKey}`;
  }
}

// ---------- Connexion MongoDB (avec nouvel essai) ----------
async function connectMongo() {
  try {
    await mongoose.connect(MONGO_URL);
    console.log("MongoDB connecté :", MONGO_URL);
  } catch (e) {
    console.warn("MongoDB indisponible, nouvel essai dans 5 s :", e.message);
    setTimeout(connectMongo, 5000);
  }
}

// ---------- Consommateur RabbitMQ (avec nouvel essai) ----------
async function startConsumer() {
  try {
    const conn = await amqp.connect(RABBIT_URL);
    conn.on("error", () => {});
    conn.on("close", () => {
      console.warn("Connexion RabbitMQ fermée, nouvel essai dans 5 s");
      setTimeout(startConsumer, 5000);
    });

    const ch = await conn.createChannel();
    await ch.assertExchange(EXCHANGE, "topic", { durable: true });
    await ch.assertQueue(QUEUE, { durable: true });
    await ch.bindQueue(QUEUE, EXCHANGE, "#");   // tous les événements de la bibliothèque
    console.log("RabbitMQ connecté, en attente d'événements...");

    ch.consume(QUEUE, async (msg) => {
      if (!msg) return;
      try {
        const event = JSON.parse(msg.content.toString());
        const key = msg.fields.routingKey;
        const doc = await Notification.create({
          type: key,
          message: buildMessage(key, event),
          payload: event,
        });
        console.log("Notification enregistrée :", doc.message);
        ch.ack(msg);
      } catch (e) {
        console.error("Message rejeté :", e.message);
        ch.nack(msg, false, false);
      }
    });
  } catch (e) {
    console.warn("RabbitMQ indisponible, nouvel essai dans 5 s :", e.message);
    setTimeout(startConsumer, 5000);
  }
}

// ---------- API REST ----------
const app = express();

// X-User-Name / X-User-Admin sont ajoutés par la gateway à partir du token JWT
function identity(req) {
  const user = req.get("X-User-Name");
  const admin = req.get("X-User-Admin") === "true";
  return { user, restricted: !!user && !admin };   // sans en-tête (appel direct) : pas de restriction
}

function escapeRegex(text) {
  return text.replace(/[.*+?^${}()|[\]\\]/g, "\\$&");
}

app.get("/notifications", async (req, res) => {
  const { user, restricted } = identity(req);
  // ADMIN : toutes les notifications ; utilisateur : uniquement les siennes
  const filter = restricted
    ? { "payload.borrowerName": new RegExp("^" + escapeRegex(user) + "$", "i") }
    : {};
  const list = await Notification.find(filter).sort({ createdAt: -1 }).limit(50);
  res.json(list);
});

app.delete("/notifications", async (req, res) => {
  if (identity(req).restricted) {
    return res.status(403).json({ message: "Réservé aux administrateurs" });
  }
  await Notification.deleteMany({});
  res.status(204).end();
});

app.get("/openapi.json", (req, res) => res.json(openapi));
app.use("/api-docs", swaggerUi.serve, swaggerUi.setup(openapi));
app.get("/health", (req, res) => res.json({ status: "UP" }));

app.listen(PORT, () => console.log(`notification-service démarré sur le port ${PORT}`));
connectMongo();
startConsumer();
