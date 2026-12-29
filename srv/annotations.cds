using KnowledgeAdminService from './knowledge-service';

annotate KnowledgeAdminService.Documents with @(
  UI: {
    HeaderInfo: {
      TypeName: 'Document',
      TypeNamePlural: 'Documents',
      Title: { Value: title },
      Description: { Value: fileName }
    },
    SelectionFields: [ title, status, category ],
    LineItem: [
      { Value: title, Label: 'Title' },
      { Value: fileName, Label: 'File' },
      { Value: mimeType, Label: 'Type' },
      { Value: status, Label: 'Status' },
      { Value: chunkCount, Label: 'Chunks' },
      { Value: category, Label: 'Category' },
      {
        $Type: 'UI.DataFieldForAction',
        Action: 'KnowledgeAdminService.reindex',
        Label: 'Re-index'
      }
    ],
    Identification: [
      {
        $Type: 'UI.DataFieldForAction',
        Action: 'KnowledgeAdminService.reindex',
        Label: 'Re-index'
      }
    ],
    Facets: [
      {
        $Type: 'UI.ReferenceFacet',
        ID: 'Details',
        Label: 'Details',
        Target: '@UI.FieldGroup#Details'
      },
      {
        $Type: 'UI.ReferenceFacet',
        ID: 'File',
        Label: 'File',
        Target: '@UI.FieldGroup#File'
      },
      {
        $Type: 'UI.ReferenceFacet',
        ID: 'Chunks',
        Label: 'Chunks',
        Target: 'chunks/@UI.LineItem'
      }
    ],
    FieldGroup#Details: {
      Data: [
        { Value: title },
        { Value: category },
        { Value: fileName },
        { Value: mimeType },
        { Value: status },
        { Value: chunkCount },
        { Value: contentHash },
        { Value: errorMessage },
        { Value: rawContent }
      ]
    },
    FieldGroup#File: {
      Data: [
        { Value: content, Label: 'Uploaded file' }
      ]
    }
  }
);

annotate KnowledgeAdminService.DocumentChunks with @(
  UI: {
    HeaderInfo: {
      TypeName: 'Chunk',
      TypeNamePlural: 'Chunks',
      Title: { Value: sectionTitle }
    },
    LineItem: [
      { Value: chunkIndex, Label: 'Index' },
      { Value: sectionTitle, Label: 'Section' },
      { Value: pageNumber, Label: 'Page' },
      { Value: tokenCount, Label: 'Tokens' },
      { Value: embeddingModel, Label: 'Embedding model' },
      { Value: content, Label: 'Content' }
    ]
  }
);

annotate KnowledgeAdminService.QueryAuditLogs with @(
  UI: {
    HeaderInfo: {
      TypeName: 'Audit entry',
      TypeNamePlural: 'Audit log',
      Title: { Value: question },
      Description: { Value: askedBy }
    },
    SelectionFields: [ askedBy, status, providerName ],
    LineItem: [
      { Value: askedAt, Label: 'Asked at' },
      { Value: askedBy, Label: 'Asked by' },
      { Value: question, Label: 'Question' },
      { Value: status, Label: 'Status' },
      { Value: providerName, Label: 'Provider' },
      { Value: modelName, Label: 'Model' },
      { Value: latencyMs, Label: 'Latency ms' },
      { Value: citedDocumentIds, Label: 'Cited documents' }
    ],
    Facets: [
      {
        $Type: 'UI.ReferenceFacet',
        ID: 'AuditDetails',
        Label: 'Details',
        Target: '@UI.FieldGroup#AuditDetails'
      }
    ],
    FieldGroup#AuditDetails: {
      Data: [
        { Value: askedAt },
        { Value: askedBy },
        { Value: question },
        { Value: answerPreview },
        { Value: citedDocumentIds },
        { Value: providerName },
        { Value: modelName },
        { Value: latencyMs },
        { Value: status }
      ]
    }
  }
);
