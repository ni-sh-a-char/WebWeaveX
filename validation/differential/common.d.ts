export interface VectorRow {
  id: string;
  canonical_output?: unknown;
  [key: string]: unknown;
}

export interface VectorFamilyResult {
  source: string;
  vectors: VectorRow[];
  skip: boolean;
}

export function loadVectorFamily(family: string): VectorFamilyResult;
