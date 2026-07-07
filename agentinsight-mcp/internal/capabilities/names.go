package capabilities

import (
	"fmt"
	"sort"
)

const (
	NameContext   = "context"
	NameAnalytics = "analytics"
	NameRecommend = "recommend"
	NameSkills    = "skills"
	NameDefault   = "default"
	NameAll       = "all"
)

var DefaultToolsets = []string{NameContext, NameAnalytics, NameRecommend}
var AllToolsets = []string{NameContext, NameAnalytics, NameRecommend, NameSkills}

var definitions = map[string][]string{
	NameContext:   {"get_recent_sessions", "get_session_summary", "search_sessions"},
	NameAnalytics: {"get_token_usage_summary", "get_repository_summary"},
	NameRecommend: {"recommend_context_for_task"},
	NameSkills:    {"get_skill_run_summary"},
}

func EnabledTools(selected []string) (map[string][]string, error) {
	expanded := expand(selected)
	result := make(map[string][]string)
	for _, name := range expanded {
		tools, ok := definitions[name]
		if !ok {
			return nil, fmt.Errorf("unknown toolset %q", name)
		}
		result[name] = append([]string(nil), tools...)
	}
	return result, nil
}

func Valid(name string) bool {
	if name == NameDefault || name == NameAll {
		return true
	}
	_, ok := definitions[name]
	return ok
}

func Names() []string {
	names := make([]string, 0, len(definitions)+2)
	for name := range definitions {
		names = append(names, name)
	}
	names = append(names, NameDefault, NameAll)
	sort.Strings(names)
	return names
}

func expand(selected []string) []string {
	if len(selected) == 0 {
		return []string{"context", "analytics", "recommend"}
	}
	seen := map[string]bool{}
	expanded := make([]string, 0)
	for _, name := range selected {
		switch name {
		case NameDefault:
			for _, defaultName := range DefaultToolsets {
				if !seen[defaultName] {
					seen[defaultName] = true
					expanded = append(expanded, defaultName)
				}
			}
		case NameAll:
			for _, allName := range AllToolsets {
				if !seen[allName] {
					seen[allName] = true
					expanded = append(expanded, allName)
				}
			}
		default:
			if !seen[name] {
				seen[name] = true
				expanded = append(expanded, name)
			}
		}
	}
	return expanded
}
