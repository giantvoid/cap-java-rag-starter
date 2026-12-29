sap.ui.define(
  ["sap/ui/core/mvc/Controller", "sap/ui/model/json/JSONModel", "sap/m/MessageToast"],
  function (Controller, JSONModel, MessageToast) {
    "use strict";

    return Controller.extend("de.makarevych.caprag.chat.controller.Chat", {
      onInit: function () {
        this.getView().setModel(
          new JSONModel({
            question: "",
            topK: 3,
            answer: "",
            statusText: "",
            statusState: "None",
            citations: []
          }),
          "chat"
        );
      },

      onAsk: function () {
        const model = this.getView().getModel("chat");
        const bundle = this.getView().getModel("i18n").getResourceBundle();
        const question = (model.getProperty("/question") || "").trim();
        if (!question) {
          MessageToast.show(bundle.getText("emptyQuestion"));
          return;
        }
        const topK = Number(model.getProperty("/topK")) || 3;
        fetch("/api/chat/ask", {
          method: "POST",
          credentials: "include",
          headers: { "Content-Type": "application/json", Accept: "application/json" },
          body: JSON.stringify({ question: question, topK: topK })
        })
          .then(function (response) {
            if (!response.ok) {
              throw new Error("HTTP " + response.status);
            }
            return response.json();
          })
          .then(function (result) {
            model.setProperty("/answer", result.answer || "");
            model.setProperty("/citations", result.citations || []);
            model.setProperty(
              "/statusText",
              result.hasSufficientContext ? bundle.getText("grounded") : bundle.getText("noContext")
            );
            model.setProperty("/statusState", result.hasSufficientContext ? "Success" : "Warning");
          })
          .catch(function () {
            model.setProperty("/answer", "");
            model.setProperty("/citations", []);
            model.setProperty("/statusText", bundle.getText("requestFailed"));
            model.setProperty("/statusState", "Error");
          });
      }
    });
  }
);
