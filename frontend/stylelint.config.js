/** Enforces ARCHITECTURE §9.5: component CSS takes colors, spacing and type from tokens only. */
const FIXED_LENGTH = /\d(px|r?em|pt|ch|vh|vw)\b/;

export default {
  extends: 'stylelint-config-standard',
  rules: {
    'color-no-hex': true,
    'color-named': 'never',
    'function-disallowed-list': [/^(rgb|hsl)a?$/, 'hwb', /^(ok)?(lab|lch)$/, 'color'],
    'declaration-no-important': true,
    'declaration-property-value-disallowed-list': {
      '/^(margin|padding|gap|row-gap|column-gap|font|border-radius|box-shadow)/': [FIXED_LENGTH],
    },
    'selector-max-id': 0,
    'selector-max-compound-selectors': 2,
    'selector-class-pattern': '^[a-z][a-zA-Z0-9]*$',
  },
  overrides: [
    {
      files: ['**/*.module.css'],
      // Tokens are defined only in tokens.css.
      rules: { 'selector-max-type': 0, 'property-disallowed-list': ['/^--/'] },
    },
    {
      files: ['src/app/theme/tokens.css'],
      rules: { 'color-no-hex': null, 'color-named': null, 'function-disallowed-list': null },
    },
  ],
};
