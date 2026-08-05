package com.mutamar.conference.dto;

import com.mutamar.conference.Organisation;
import lombok.Getter;

@Getter
public class OrganisationResponse {

    private final Long id;
    private final String name;
    private final String abbr;

    private OrganisationResponse(Long id, String name, String abbr) {
        this.id = id;
        this.name = name;
        this.abbr = abbr;
    }

    public static OrganisationResponse from(Organisation org) {
        return new OrganisationResponse(org.getId(), org.getName(), org.getAbbr());
    }
}
