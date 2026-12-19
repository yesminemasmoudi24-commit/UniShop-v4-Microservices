-- Produits de démonstration du catalogue.
-- Identifiants FIXES + INSERT IGNORE : exécutable à chaque démarrage et par plusieurs instances
-- en même temps sans créer de doublons (la clé primaire rejette la 2e insertion).
-- Correction d'une condition de course : avec un remplissage « si la table est vide » en Java,
-- deux instances démarrées ensemble inséraient chacune les 4 produits (8 au total).
INSERT IGNORE INTO produit (id, nom, description, prix, categorie, stock) VALUES
  (1, 'Ordinateur portable', 'Ordinateur portable pour les études et le développement.', 1899.00, 'Informatique', 12),
  (2, 'Souris sans fil', 'Souris sans fil avec récepteur USB.', 49.90, 'Accessoires', 40),
  (3, 'Clavier USB', 'Clavier USB AZERTY.', 69.00, 'Accessoires', 25),
  (4, 'Casque audio', 'Casque audio filaire avec microphone.', 119.50, 'Audio', 18);
