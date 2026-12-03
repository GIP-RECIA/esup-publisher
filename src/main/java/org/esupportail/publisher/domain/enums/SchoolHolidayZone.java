package org.esupportail.publisher.domain.enums;

import java.time.ZoneId;
import java.util.Arrays;

public enum SchoolHolidayZone {
    AIX_MARSEILLE("Aix-Marseille"), AMIENS("Amiens"), BESANCON("Besançon"), BORDEAUX("Bordeaux"), CAEN("Caen"),
    CLERMONT_FERRAND("Clermont-Ferrand"), CORSE("Corse"), CRETEIL("Créteil"), DIJON("Dijon"), GRENOBLE("Grenoble"),
    GUADELOUPE("Guadeloupe", "America/Guadeloupe"), GUYANE("Guyane", "America/Cayenne"), LILLE("Lille"), LIMOGES("Limoges"), LYON("Lyon"), MARTINIQUE("Martinique", "America/Martinique"),
    MAYOTTE("Mayotte", "Indian/Mayotte"), MONTPELLIER("Montpellier"), NANCY_METZ("Nancy-Metz"), NANTES("Nantes"), NICE("Nice"),
    NORMANDIE("Normandie"), NOUVELLE_CALEDONIE("Nouvelle Calédonie", "Pacific/Noumea"), ORLEANS_TOURS("Orléans-Tours"), PARIS("Paris"),
    POITIERS("Poitiers"), POLYNESIE("Polynésie", "Pacific/Tahiti"), REIMS("Reims"), RENNES("Rennes"), ROUEN("Rouen"), REUNION("Réunion", "Indian/Reunion"),
    SAINT_PIERRE_ET_MIQUELON("Saint Pierre et Miquelon", "America/Miquelon"), STRASBOURG("Strasbourg"), TOULOUSE("Toulouse"),
    VERSAILLES("Versailles"), WALLIS_ET_FUTUNA("Wallis et Futuna", "Pacific/Wallis");

    private final String location;
    private final ZoneId timeZone;

    SchoolHolidayZone(final String location) {
        this(location, ZoneId.of("Europe/Paris"));
    }

    SchoolHolidayZone(final String location, final String timeZone) {
        this(location, ZoneId.of(timeZone));
    }

    SchoolHolidayZone(final String location, final ZoneId timeZone) {
        this.location = location;
        this.timeZone = timeZone;
    }

    public String getLocation() {
        return location;
    }

    public ZoneId getTimeZone() {
        return timeZone;
    }

    public static SchoolHolidayZone fromLocation(final String location) {
        return Arrays.stream(values()).filter(academy -> academy.location.equals(location)).findFirst().orElse(null);
    }
}
