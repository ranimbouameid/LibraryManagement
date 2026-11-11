// Documentation OpenAPI du service de notifications
module.exports = {
  openapi: "3.0.1",
  info: { title: "notification-service", version: "1.0.0",
          description: "Notifications créées à partir des événements RabbitMQ (stockées dans MongoDB)" },
  servers: [{ url: "/" }],
  components: { securitySchemes: { "bearer-jwt": { type: "http", scheme: "bearer", bearerFormat: "JWT" } } },
  security: [{ "bearer-jwt": [] }],
  paths: {
    "/notifications": {
      get: {
        tags: ["Notifications"],
        summary: "Lister les notifications (la plus récente en premier)",
        responses: { 200: { description: "Liste des notifications" } }
      },
      delete: {
        tags: ["Notifications"],
        summary: "Supprimer toutes les notifications",
        responses: { 204: { description: "Supprimées" } }
      }
    }
  }
};
