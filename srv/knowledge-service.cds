using { sap.cap.rag as db } from '../db/schema';

// Relative paths: CAP Java prefixes the OData V4 base path.
// application.yaml sets that base path to `/`, so the public URLs are
// /api/admin and /api/chat as specified.
service KnowledgeAdminService @(path: 'api/admin', requires: 'KnowledgeAdmin') {
  @odata.draft.enabled
  entity Documents as projection on db.Documents actions {
    action reindex() returns Documents;
  };

  @readonly
  entity DocumentChunks as projection on db.DocumentChunks;

  @readonly
  entity QueryAuditLogs as projection on db.QueryAuditLogs;
}

service KnowledgeChatService @(path: 'api/chat', requires: 'KnowledgeReader') {
  type Citation {
    documentId   : UUID;
    title        : String;
    sectionTitle : String;
    pageNumber   : Integer;
    excerpt      : String;
    score        : Decimal(5, 4);
  }

  type AnswerResult {
    answer               : LargeString;
    hasSufficientContext : Boolean;
    citations            : array of Citation;
    provider             : String;
    model                : String;
    latencyMs            : Integer;
  }

  action ask(question: String(2000), topK: Integer) returns AnswerResult;
}
