# CLAUDE.md

- **Models of other makers read each pull request once** (workflow `second-review.yml`), as a hint, not a gate. Where they find
  something, answer each finding before the merge, in a comment that
  starts with `Second review, verdicts:` and has a line for each: model, title, and right, wrong or not worth fixing, with the
  reason. The models are compared by these ([conventions](https://github.com/guhilling/conventions#comparing-the-models)).
