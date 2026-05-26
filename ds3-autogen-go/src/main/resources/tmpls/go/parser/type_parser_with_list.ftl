<#include "base_type_parser.ftl" />

func parse${modelName}Slice(tagName string, xmlNodes []XmlNode, aggErr *AggregateError, logger sdk_log.Logger) []${modelName} {
	var result []${modelName}
	for _, curXmlNode := range xmlNodes {
		if curXmlNode.XMLName.Local == tagName {
			var curResult ${modelName}
			curResult.parse(&curXmlNode, aggErr, logger)
			result = append(result, curResult)
		} else {
			logger.Warningf("Discovered unexpected xml tag '%s' when expected tag '%s' when parsing ${modelName} struct.", curXmlNode.XMLName.Local, tagName)
		}
	}
	return result
}
