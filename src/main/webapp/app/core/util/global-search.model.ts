export interface IGlobalSearchResult {
  id: number;
  type: 'CLIENT' | 'ANIMAL' | 'MEDECIN' | 'CLINIQUE';
  label: string;
  subtitle: string;
}

export interface IGlobalSearchResponse {
  clients: IGlobalSearchResult[];
  animaux: IGlobalSearchResult[];
  medecins: IGlobalSearchResult[];
  cliniques: IGlobalSearchResult[];
}

export type GlobalSearchCategory = 'clients' | 'animaux' | 'medecins' | 'cliniques';

export interface IGlobalSearchGroup {
  key: GlobalSearchCategory;
  results: IGlobalSearchResult[];
}
