# Journal

App Android de notes, hors ligne. Une note est une page de texte ; un mot sélectionné devient un dossier.

- L'interface : `app/src/main/assets/index.html`
- Le téléphone (base de notes, export, import, retour) : `app/src/main/java/be/guillaume/journal/`
- Chaque envoi sur `main` fabrique un APK signé, à télécharger dans **Releases**.

La clé de signature est dans le secret `JOURNAL_CLE` du dépôt. La perdre empêche toute mise à jour de l'app installée.
Aucune permission Internet : les notes restent dans le téléphone. Pense à les exporter (⋯, puis Exporter).
