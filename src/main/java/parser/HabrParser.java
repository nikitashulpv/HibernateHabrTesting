package parser;

import dto.ParsedPublicationDto;

import java.util.List;

public interface HabrParser {
    List<ParsedPublicationDto> parseArticles();
}