# Release Checklist

Use this checklist before creating a distributable build.

## Version and build

- [ ] Update `versionCode` and `versionName` in `app/build.gradle.kts`.
- [ ] Confirm the release build uses the intended application ID and target SDK.
- [ ] Run a clean release build and review the generated artifact.

## Product review

- [ ] Verify expense, budget, goal, subscription, and analytics flows.
- [ ] Verify notification permission and subscription reminder behavior.
- [ ] Verify the renewals widget updates and opens the expected app destination.
- [ ] Review backup and restore behavior for the current data model.
- [ ] Check light and dark themes and supported device sizes.

## Privacy and distribution

- [ ] Confirm the privacy disclosures and store listing accurately describe data handling.
- [ ] Confirm no secrets, test data, or personal files are included in the release or Git commit.
- [ ] Sign the release artifact with the intended protected signing key.
- [ ] Archive the release notes and final artifact securely.

## After release

- [ ] Record the released version and build artifact location.
- [ ] Monitor reported crashes and user feedback.
