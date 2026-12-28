package fr.tristan.brawldraft;

/** Bans v50 : classement par map et ordre de pick, fusion de
 *  la table deepdraft v37 (bonus par rang x0,25), de la menace
 *  saison (base modèle complet x400) et de la valeur
 *  marginale du ban mesurée en simulation de draft (picks
 *  softmax saison, juge MLP indépendant ; draft-v50/exp_sim.py).
 *  First pick protégé quand nous commençons (démotion du plus
 *  fort base). 3 premiers = bans conseillés classés, 5 suivants
 *  en réserve. Généré par draft-v50/gen_bantable_v50.py, ne pas
 *  éditer à la main. À chaque patch : régénérer (deepdraft +
 *  saison) comme indiqué dans le README. */
public class BanTable {
    // [mode][map][0 = ennemi first (nous last), 1 = nous first][rang]
    public static final String[][][][] TOP={
    {
      {{"Chester","Surge","Tara","Mortis","Rosa","Spike","Shelly","Moe"},{"Surge","Shelly","Sandy","Emz","Amber","Mortis","Bo","Griff"}},
      {{"Surge","Janet","Rico","Mortis","Melodie","Chester","Spike","Stu"},{"Rico","Chester","Melodie","Janet","Bo","Tara","Spike","Mortis"}},
      {{"Melodie","Chester","Mortis","Bo","Tara","Stu","Lily","Janet"},{"Chester","Rico","Nori","Lou","Janet","Surge","Bull","Bo"}},
      {{"Chester","Surge","Rico","Mortis","Melodie","Bo","Tara","Amber"},{"Chester","Gale","Rico","Janet","Tara","Mortis","Starr Nova","Emz"}},
    },
    {
      {{"Chester","Gale","Frank","Rico","Bibi","Spike","Doug","Shelly"},{"Chester","Surge","Doug","Bibi","Gale","Bull","Jacky","Spike"}},
      {{"Willow","Surge","Bibi","Frank","Hank","Lou","Rico","Shade"},{"Surge","Larry & Lawrie","Willow","Spike","Amber","Bibi","Frank","Thunder Frogs"}},
      {{"Rosa","Chester","Bibi","Jacky","Frank","Spike","Nita","Doug"},{"Bibi","Frank","Jacky","Surge","Chester","Doug","Lou","El Primo"}},
      {{"Melodie","Chester","Willow","Thunder Frogs","Amber","Larry & Lawrie","Ollie","Spike"},{"Willow","Larry & Lawrie","Lou","Bibi","Hank","Spike","Amber","Jacky"}},
    },
    {
      {{"Colt","8-Bit","Nori","Colette","Kaze","Eve","Bibi","Melodie"},{"Nori","Melodie","Colette","Angelo","Bibi","Colt","Brock","Eve"}},
      {{"Nori","Bibi","Nita","Bull","Rico","Mico","Melodie","8-Bit"},{"Melodie","Bibi","Nita","Colette","Mico","Lily","Rico","Bull"}},
      {{"Nori","Colt","8-Bit","Melodie","Surge","Bibi","Bull","Colette"},{"Melodie","Nori","Colette","Bibi","Mico","Angelo","Finx","8-Bit"}},
      {{"Nori","Colette","Colt","8-Bit","Brock","Penny","Mico","Jessie"},{"Melodie","Colette","Nori","Penny","Mico","8-Bit","Jessie","Angelo"}},
    },
    {
      {{"Chuck","Amber","Surge","Bo","Sandy","Chester","Kenji","Rosa"},{"Hank","Bo","Gale","Spike","Lou","Sandy","Rosa","Nita"}},
      {{"Larry & Lawrie","Chuck","Surge","Sandy","Amber","Lou","Hank","Bea"},{"Sandy","Amber","Bea","Larry & Lawrie","Chester","Draco","Frank","Emz"}},
      {{"Juju","Chuck","Hank","Chester","Nori","Bibi","Larry & Lawrie","Kenji"},{"Chuck","Melodie","Hank","Bibi","Larry & Lawrie","Nori","Kenji","Mortis"}},
      {{"Chester","Gale","Bo","Pam","Draco","Lou","Amber","Melodie"},{"Gale","Bo","Surge","Chester","Draco","8-Bit","Sandy","Lou"}},
    },
    {
      {{"Brock","Mortis","Najia","Thunder Frogs","Squeak","Mandy","Mina","Amber"},{"Najia","Vince","Piper","Thunder Frogs","Gray","Mina","Mr. P","Pearl"}},
      {{"Brock","Piper","Belle","Najia","Pearl","Vince","Amber","Nani"},{"Piper","Najia","Nani","Surge","Pearl","Melodie","Byron","Mortis"}},
      {{"Rico","Brock","Lou","Gray","Vince","Penny","Squeak","Mandy"},{"Surge","Rico","Mr. P","Brock","Amber","Thunder Frogs","Willow","Gray"}},
      {{"Najia","Piper","Brock","Nani","Gray","Mandy","Mina","Squeak"},{"Brock","Nani","Mr. P","Squeak","Melodie","Piper","Byron","Najia"}},
    },
    {
      {{"Brock","Mandy","Rico","Thunder Frogs","Najia","Gray","Piper","Pearl"},{"Rico","Najia","Thunder Frogs","Gray","Piper","Pearl","Brock","Melodie"}},
      {{"Brock","Pearl","Edgar","Najia","Mandy","Thunder Frogs","Shelly","Grom"},{"Pearl","Gray","Edgar","Grom","Thunder Frogs","Shelly","Doug","Najia"}},
      {{"Brock","Pearl","Gray","Colt","Najia","Thunder Frogs","Mandy","Shelly"},{"Mandy","Piper","Pearl","Colt","Gray","Shelly","Rico","Najia"}},
      {{"Pearl","Brock","Angelo","Najia","Mandy","Vince","Squeak","Gray"},{"Mandy","Angelo","Nani","Pearl","Amber","Mr. P","Squeak","Piper"}},
    },
    };
    /** Bonus décroissant selon le rang appris, 0 hors table. */
    static double bonus(int mode,int map,boolean teamFirst,String name){
        if(mode<0||map<0||mode>=TOP.length||map>=TOP[mode].length)return 0;
        String[] t=TOP[mode][map][teamFirst?1:0];
        double[] w={1000,830,680,560,470,400,350,310};
        for(int i=0;i<t.length&&i<w.length;i++)if(t[i].equals(name))return w[i];
        return 0;
    }
    static int rank(int mode,int map,boolean teamFirst,String name){
        if(mode<0||map<0||mode>=TOP.length||map>=TOP[mode].length)return -1;
        String[] t=TOP[mode][map][teamFirst?1:0];
        for(int i=0;i<t.length;i++)if(t[i].equals(name))return i;
        return -1;
    }
}
