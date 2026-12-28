package it.acquario.api.valutazione;

public enum Livello {
    OK,
    ATTENZIONE,
    PERICOLO;

    Livello peggiore(Livello altro) {
        return compareTo(altro) >= 0 ? this : altro;
    }
}
