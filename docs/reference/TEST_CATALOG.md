# Test catalog

[Documentation index](../README.md) · [Testing guide](../TESTING.md)

Generated inventory of declared `@Test` methods. Names describe intended coverage; this is not a run report. Ignore annotations below remain acceptance gaps until executed on a supported target.

## JVM tests

### AccountApiTest

[Source](../../android/app/src/test/java/net/wingress/mobivious/AccountApiTest.kt) — Account Api declared scenarios; exact cases are enumerated in the test catalog.

- `registrationChallengeAndSignupUseCapturedInstanceWithoutBearer`
- `wrongCurrentPasswordDoesNotExpireTheBearerButRevocationDoes`
- `credentialsSessionsAndTokensRetainTheirContracts`
- `oldServersAndOldScopesExplainTheRequiredUpdate`
- `lateLoginCannotBindItsTokenToAnotherInstance`
- `guidedAndAdvancedPermissionsRequireAnExplicitValidSelection`
- `staleAccountOperationsNeverSendOrAcceptCredentialsForAnotherAccount`

### AiFilterTest

[Source](../../android/app/src/test/java/net/wingress/mobivious/AiFilterTest.kt) — AI-filter preference/API/cache/concurrency regressions with virtual-time page-wait and single-retry boundaries.

- `preferencesRoundTripSparsePatchesAndPausePreserveAllActions`
- `legacyChoicesAndInvalidCanonicalValuesFollowWebsiteRules`
- `hideWinsAndReplacementUsesBlocklistWithoutHidingLibrary`
- `scopedSearchesAndLibraryNeverUseDiscoveryActions`
- `apiUsesPublicBoundedQueriesAndParsesUnavailableLists`
- `batchesDeduplicatesExpiresAndInvalidatesWhenListVersionChanges`
- `overlappingSurfacesShareInflightChannelAndListWork`
- `unknownResponsesAreRetriedOnLaterLoadsAndFailuresKeepKnownMatches`
- `boundedPageWaitLeavesTheBackgroundRequestAlive`
- `pendingClassificationsRetryOnlyOnceAfterFiveSeconds`
- `aLateBatchCannotRestoreAnOlderListSnapshot`
- `pauseAndInstanceChangesCancelOldWorkAndDoNotScheduleDisabledLists`

### AnnotationsViewingTest

[Source](../../android/app/src/test/java/net/wingress/mobivious/AnnotationsViewingTest.kt) — Annotation XML safety/timing/isolation and public API limits; preference/link/projection and sensor math contracts.

- `archivePreservesAppearanceActionsAndAbsoluteTiming`
- `unsafeXmlAndOversizedArchivesAreRejectedAndUnsafeLinksAreInert`
- `suspensionCancellationDismissalAndOccurrenceIsolation`
- `annotationsApiIsPublicBoundedAndMissingArchivesAreEmpty`
- `preferenceDefaultsSparseSavesLinksAndProjectionMetadataRoundTrip`
- `projectionResolutionPanningClampingAndKnownDirections`

### AudioSelectionTest

[Source](../../android/app/src/test/java/net/wingress/mobivious/AudioSelectionTest.kt) — Preferred-audio parsing, API patches, regional matching, original/DRC fallback and manual restoration scenarios.

- `preferenceCatalogNormalizesAndKeepsRegionalChoicesWithoutCaptionVariants`
- `storedPreferencesRoundTripAndOnlyPatchAudio`
- `accountAudioPatchesAreAuthenticatedSparseAndReadsUseTheSameField`
- `originalsStableAndDubsIgnoreManifestOrderingAndSelectHighestBitrate`
- `regionalChoicesAreExactAndGeneralLanguagesPreferExactBeforeRegionalTracks`
- `duplicateItagsAreMatchedUsingLanguageProcessingAndBitrate`
- `originalLanguageAndDubRolesOverrideConflictingUpstreamDefaults`
- `processedDubsAreNotUsedForStableOriginalOrLanguagePreferences`
- `unknownOriginalMetadataRetainsDefaultAndUnsupportedTracksAreExcluded`
- `bitrateTiesRetainManifestOrderAcrossLanguageSortedMenus`
- `manualTrackSurvivesRenditionIdChangesAndFallbackWithoutChangingCapturedDefaults`
- `reusedRenditionIdCannotRestoreAnotherLanguage`
- `legacyManifestLanguageTagsMatchCanonicalPreferences`

### AvatarsTest

[Source](../../android/app/src/test/java/net/wingress/mobivious/AvatarsTest.kt) — Avatars declared scenarios; exact cases are enumerated in the test catalog.

- `parsesModernLegacyAndMissingAvatarsAcrossModels`
- `normalizesAllSupportedSourcesToOneInstanceImage`
- `preservesQueryAndEncodedPathWithoutLeakingFragments`
- `refusesUnrelatedAndMalformedSources`
- `instanceChangesProduceDistinctCacheKeys`
- `initialsPreserveUnicodeAndUseIconForNonletters`
- `thinModeAndOwnerSuppressionApplyWithoutHidingOtherCreators`
- `detailedHistoryRetainsAvatarAlongsideSavedMetadata`
- `existingApiResponsesNeedNoAvatarMetadataRequests`
- `imageClientNeverFollowsRedirectsOrSendsCredentials`

### BufferRecoveryTest

[Source](../../android/app/src/test/java/net/wingress/mobivious/BufferRecoveryTest.kt) — Automatic buffer recovery timing, exhaustion, cancellation, stable progress, error exclusions and diagnostic privacy.

- `threeDelayedRefreshesThenManualRecoveryAndDuplicateEvents`
- `cancellationInvalidatesPendingWorkAndReadyDoesNotResetBudget`
- `onlyThirtySecondsOfUninterruptedAdvancingPlaybackReplenishesBudget`
- `policyIncludesRecoverableSourceAndDecoderFailuresButExcludesPermanentAndOfflineErrors`
- `diagnosticsContainClassesAndCodesWithoutMessagesOrSignedUrls`

### CaptionAppearanceTest

[Source](../../android/app/src/test/java/net/wingress/mobivious/CaptionAppearanceTest.kt) — Caption appearance serialization, supported choices, corruption defaults and profile storage failure/isolation.

- `defaultsAndEverySupportedChoiceRoundTrip`
- `corruptAndUnsupportedValuesRestoreSafeDefaults`
- `profilesKeepStylesAcrossRecreationAndFailedWritesDoNotReplaceThem`

### ChannelSpoilersTest

[Source](../../android/app/src/test/java/net/wingress/mobivious/ChannelSpoilersTest.kt) — Channel rule normalization, expiry, sparse changes, lookup isolation and reveal state tests.

- `normalizationMatchesWebsiteAndKeepsInvalidDelaysOut`
- `sparseChangesAndDeletionPreserveOtherChannelsAndGuestNames`
- `exactExpiryUnknownAndFutureDatesRemainCorrect`
- `pendingRulesNeverExposeTitlesAndRevealModesAreExplicit`
- `lookupsBatchDeduplicateRetainMissesAndSkipKnownOrInactiveRules`
- `accountChangeRejectsLateLookupAndReveals`
- `publicLookupUsesBoundedCacheEndpointWithoutAuthentication`

### ChannelTest

[Source](../../android/app/src/test/java/net/wingress/mobivious/ChannelTest.kt) — Channel declared scenarios; exact cases are enumerated in the test catalog.

- `metadataKeepsAdvertisedTabsAndIgnoresMalformedEntries`
- `supportedTabsUseStableOrderAndPreferUploads`
- `refreshPreservesAnAvailableSelectionAndFallsBackWhenItDisappears`
- `firstPagesOmitDefaultEmptyAndWhitespaceTokensOnBothEndpoints`
- `followUpPagesPreserveOpaqueTokensAndParseVideosAndEndOfList`
- `transientErrorsCanRetryTheSameSelectedEndpointFromItsFirstPage`

### ChaptersTest

[Source](../../android/app/src/test/java/net/wingress/mobivious/ChaptersTest.kt) — Chapters declared scenarios; exact cases are enumerated in the test catalog.

- `manualDescriptionIncludesMinuteAndHourTimestamps`
- `shortLaterChaptersSortAndKeepTheFirstDuplicateWithUnicodeTitles`
- `unicodeWhitespaceAroundBulletsTimestampsAndTitlesIsPreserved`
- `malformedOverflowingMissingAndOutOfDurationEntriesAreRejected`
- `titlesRemainPlainTextAndApiUsesOnlyTheSuppliedDescription`
- `currentChapterUsesExactBoundariesWithoutInventingAnInitialChapter`
- `runtimeDurationAndLiveChangesRemoveUnavailableChapters`

### ClipsTest

[Source](../../android/app/src/test/java/net/wingress/mobivious/ClipsTest.kt) — Clips declared scenarios; exact cases are enumerated in the test catalog.

- `nativeAndLegacyKeepPreciseBoundsAndSafeIdentity`
- `missingAndInvalidBoundsNeverBecomeFullVideoPlayback`
- `sourceAvatarSurvivesClipPlaybackHandoffAndRestoration`
- `unicodeTitlesAndLimitsMatchTheServer`
- `tenthSecondFieldsHandleLongArchivesAndRejectMalformedValues`
- `clipAndChannelLinksRetainOriginAndDoNotTreatClipsAsVideoLinks`
- `storyboardCuesResolveSpritesAndIgnoreMalformedBlocks`
- `apiListsCreatesAndDeletesWithExactFieldsAndScopes`
- `missingScopeExplainsTokenRenewalAndStaleContextsSendNothing`
- `storyboardReadsArePublicAndLimitedToTheInstance`
- `creationRejectsInvalidDraftsBeforeSendingAndDropsLateAccountResponses`

### CloudflareAccessTest

[Source](../../android/app/src/test/java/net/wingress/mobivious/CloudflareAccessTest.kt) — Cloudflare classification, credential isolation, concurrent rotation/discovery recovery, bounded confirmation, expiry and cancellation.

- `challengeHeaderPrecedesStatusJsonAndAccountExpiry`
- `clearanceUsesActualExpiryAgentOriginAndBootstrapIsolation`
- `sessionCookiesAreNotPersistedAcrossInstances`
- `rejectedNativeProbeDoesNotSaveCookieOrPublishRecovery`
- `edgeClearanceAndBackendPassMustBothBeAccepted`
- `aFreshBrowserCandidateCanRecoverAfterNativeRejection`
- `edgeRecoveryPreservesUnsupportedDiscoveryButNotOutages`
- `redirectsStripClearanceAndAgentButPreserveRange`
- `rotationAndDeletionOnlyAcceptClearanceFromCurrentOrigin`
- `lateChallengeReplaysOnlySafeReadsOnceAndCannotRejectNewClearance`
- `cancelledAndStaleProbesCannotPersistClearance`
- `successfulNativeProbePersistsItsRotatedCookie`
- `cookieExpiringDuringProbeCannotPublishRecovery`
- `cancellationClosesProbeWithoutSavingItsCandidate`
- `lateRotationsAfterAChallengeConfirmOnceBeforePublishingRecovery`
- `rotationBeforeALateChallengeReplaysTheReadWithoutReopeningVerification`
- `rejectedRotationConfirmationRetainsTheGateWithoutRetryingDuplicateResponses`
- `aContextChangeCancelsRotationConfirmationWithoutSavingOrRecovering`
- `nativeDiscoveryAfterAChallengeRecoversWithOrWithoutRotationButKeepsARequiredBackendGate`
- `normalRotationDoesNotClearAnIndependentLoginGate`

### CommentsTest

[Source](../../android/app/src/test/java/net/wingress/mobivious/CommentsTest.kt) — Comments declared scenarios; exact cases are enumerated in the test catalog.

- `modernCommentsPreserveRichContentMetadataAndReplies`
- `legacyCommentsAndMissingOptionalFieldsRemainReadable`
- `linksResolveNativeChannelsVideosTimestampsAndExternalTargets`
- `commentsApiAlwaysUsesPublicYoutubeRequestsAndEncodesOpaqueTokens`
- `commentsApiRejectsAResponseAfterTheInstanceChanges`
- `entryDoesNotFetchUntilOpenedAndCloseReopenKeepsTheListAndPosition`
- `paginationRetainsRowsCountAndFailedCursorAndDeduplicatesOverlap`
- `repliesHaveIndependentPagesErrorsAndCachedPositions`
- `duplicateLoadingIsIgnoredAndLateSortResponsesCannotOverwriteNewest`
- `videoAccountAndVisibilityChangesDiscardPendingRepliesAndCloseTheDrawer`
- `repeatedContinuationStopsRatherThanOfferingAnEndlessPage`

### CommunityTest

[Source](../../android/app/src/test/java/net/wingress/mobivious/CommunityTest.kt) — Community declared scenarios; exact cases are enumerated in the test catalog.

- `channelTabsNormalizeAliasesFollowWebsiteOrderAndDeferClips`
- `channelHeaderParsesOptionalMetadataAndSelectsAWideBanner`
- `postsKeepRootOwnerAndDisplayMetadataSeparateFromCommentReplies`
- `everyAttachmentTypeParsesWithoutDiscardingThePost`
- `proxyImagesKeepMediaSizeAndNeverUseAnUntrustedOrigin`
- `postLinksResolveDirectLegacyAndHandleFormsAndRemainSeparateFromVideoLinks`
- `videoTabsSendSortAndOpaqueTokensAsPublicRequests`
- `playlistTabsUsePlaylistResultsAndOnlyPlaylistsHaveSorting`
- `postsRelatedChannelsDetailsAndCommentsUseTheExistingServerContracts`
- `unavailablePostGetsAReadableFailure`
- `postApiDiscardsResponsesAfterAnInstanceChange`
- `videoAndPostCommentControllersRetainIndependentTargetsAndPositions`
- `restoredPostRepliesRetryPendingLoadWithoutLosingParentOrMainPosition`
- `specializedFirstPagesOmitBlankTokensAndPaginationPreservesOpaqueTokens`
- `latePostCommentResponsesCannotCrossTargetsSortsOrAccounts`
- `postReplyFailuresPreserveTheirCursorAndRepeatedContinuationsTerminate`

### ContentLinksTest

[Source](../../android/app/src/test/java/net/wingress/mobivious/ContentLinksTest.kt) — Content Links declared scenarios; exact cases are enumerated in the test catalog.

- `showsResolveAsPlaylistsAndChannelTabsWithinAcceptedOrigins`
- `bareChannelTabLinksRequireAnAcceptedHostAndRecognizedPath`
- `legacyCommentLinkOverridesNormalizeAndPreserveEmptySlotsWithoutEditingDefaults`
- `aliasesPreservePreciseTimesAndNormalizeOnlyYoutubeIndexes`
- `unsafeOriginsPathsAndOverflowAreRejected`
- `sharedAndRichLinksResolveChannelsTabsPostsAndHashtags`
- `nullableOptionsKeepExplicitFalseAndNeverChangeSavedDefaults`
- `boundsClampWithoutChangingAbsoluteCoordinates`
- `sharesUseSourceOccurrencesForDuplicatesAndOmitContextForInsertedVideos`
- `onlyModeSpeedAndProxyCarryToOtherOccurrences`
- `publicResolutionAndHashtagsUseSelectedInstanceAndEncodedValues`
- `delayedResolutionCannotCrossInstanceChanges`

### ContentVisibilityTest

[Source](../../android/app/src/test/java/net/wingress/mobivious/ContentVisibilityTest.kt) — Content Visibility declared scenarios; exact cases are enumerated in the test catalog.

- `membershipUsesBooleanMetadataAndNeverInfersFromPremiumOrTitle`
- `memberPreferenceDefaultsOffRoundTripsAndPatchesOnlyChangedFields`
- `blocksFilterOnlyDiscoverySearchAndRecommendations`
- `membershipFiltersEveryListExceptHistoryAndSearchCanOverrideBothFilters`
- `searchOverrideRetainsExplicitFalseAndResetUsesCurrentDefault`
- `hiddenPagesAndDuplicatePlaylistOccurrencesPreservePaginationAndOriginalData`
- `blockApiUsesBearerJsonAndPublicSearchUsesCorrectSortWithoutAuthorization`
- `oldServerAndScopeFailuresExplainTheRequiredUpdate`
- `confirmedSnapshotSurvivesOfflineFailureButFailedWritesDoNotChangeIt`
- `delayedRefreshCannotUndoSuccessfulBlockOrUnblock`
- `contextChangesRejectDelayedReadsAndWritesAndRestoreOnlyOwnedSnapshots`
- `mutationResponseCannotPublishIntoAnotherAccount`
- `guestsNeverSendBlockListReadsOrInheritAccountSnapshot`
- `successfulActionAfterFailedInitialReadIsStillSavedForOfflineFiltering`
- `offlinePublicCacheRetainsRawMembershipAndCanBeRefilteredWithoutAnotherRequest`

### CoreTest

[Source](../../android/app/src/test/java/net/wingress/mobivious/CoreTest.kt) — Core declared scenarios; exact cases are enumerated in the test catalog.

- `playerSeekingStaysWithinAvailableDuration`
- `offlineSnapshotsExpireAndNeverCrossAccountKeys`
- `linksAndTimestamps`
- `explicitTimeOverridesResumeAndFinishedVideosRestart`
- `completionRequiresNinetyFivePercentOrAPlaybackEnd`
- `musicGenreMatchesOnlyTheTrimmedCategory`
- `parsersKeepUnavailableHistoryAndCaptionVariants`
- `recommendationsKeepTheFirstRankedVideoWithoutCollapsingPlaylistOccurrences`
- `rejectInsecureAndCredentialBearingInstances`
- `nativeSignInAndBearerOnlyForAuthenticatedRequests`
- `apiDoesNotForwardCredentialsOnRedirectAndInvalidatesExpiredSessions`

### DeArrowTest

[Source](../../android/app/src/test/java/net/wingress/mobivious/DeArrowTest.kt) — De Arrow declared scenarios; exact cases are enumerated in the test catalog.

- `titleAndIdentityValidationMatchesServerAndKeepsOriginalVoteRules`
- `parsingPreservesProposalOrderAndPreferencePatchesContainOnlyChanges`
- `lookupsDeduplicateAndBoundConcurrencyToFour`
- `failuresAndMissingTitlesKeepOriginalUntilExplicitInvalidation`
- `lateResponseCannotCrossInstancesOrReplaceANewerLookup`
- `nativeContractUsesBearerAndJsonBooleansWithoutSendingIdentityOnReads`
- `writeTimeoutIsNotRetriedAndAnOldContextCannotWriteForANewAccount`
- `oldServersAndOldTokensHaveActionableErrorsWithoutSigningOut`
- `privateIdentityImportCannotFollowARedirectEvenWithAnInjectedClient`

### DeviceProfilesTest

[Source](../../android/app/src/test/java/net/wingress/mobivious/DeviceProfilesTest.kt) — Device Profiles declared scenarios; exact cases are enumerated in the test catalog.

- `legacyGuestCommentsNormalizeOnRestoreAndRemainScopedToTheirInstance`
- `seekPreferencesSurviveRecreationAndStayWithinTheirGuestAccountAndInstance`
- `identitiesNormalizeInstancesAndIgnoreSessionsButDistinguishReusedNames`
- `savesSurviveRecreationAndRemainIndependentForGuestAndTwoAccounts`
- `guestAudioPreferencesSurviveRecreationAndStayWithinTheirInstanceAndProfile`
- `legacyUnownedValuesGoOnlyToGuestsAndMigrationIsRepeatable`
- `existingDestinationWinsAndOtherInstanceGuestPreferencesRemainSeparate`
- `failedMigrationAndTransferDoNotDeleteSourcesOrAdvanceMarker`
- `legacyOwnedPositionsIncludingExpiredSessionNeverBecomeGuestData`
- `unreadableSavedSessionCannotMakeLegacyAccountProgressGuestData`
- `malformedLocalPreferencesDropAccountReferencesAndUnsupportedValues`
- `guestSponsorBlockDeltasPreserveOtherOverridesAndResetOnlyOneChannel`
- `guestBlockingPersistsAndDoesNotMakeAuthenticatedRequests`
- `authenticationParsesOptionalProfileAndPreferencesMetadataIsSeparate`
- `delayedProfileMetadataCannotClaimTheNextSession`

### DiscoverySearchTest

[Source](../../android/app/src/test/java/net/wingress/mobivious/DiscoverySearchTest.kt) — Discovery Search declared scenarios; exact cases are enumerated in the test catalog.

- `everyFeatureAndMediumDurationUseCanonicalParametersOnlyOnVideoTypes`
- `discoverySendsCategoryAndRegionOnlyToTrending`
- `eachSearchTypeUsesItsOwnFiltersWithoutAuthorization`
- `mixedParserPreservesOrderChannelMetadataAndMixSeed`
- `missingOptionalChannelMetadataStaysAbsentAndInvalidIdsAreSkipped`
- `legacyResultsWithoutTypeAreRecognized`
- `rawPagesGovernPaginationIncludingUnsupportedAndRepeatedPages`
- `mergingDeduplicatesWithinTypesWithoutRegrouping`
- `visibilityFiltersAllTypesAndOnlyAppliesMembershipToVideos`
- `countrySearchSupportsLocalizedNamesCodesAndDefaultCategory`
- `delayedDiscoveryAndSearchCannotEscapeAnAccountSwitch`

### DisplayFormatsTest

[Source](../../android/app/src/test/java/net/wingress/mobivious/DisplayFormatsTest.kt) — Display Formats declared scenarios; exact cases are enumerated in the test catalog.

- `compactCountsRoundAcrossUnitsWithoutLosingLargeIntegerPrecision`
- `localeChangesSeparatorsWithoutChangingSuffixesOrSourcePrecision`
- `sizesDurationsAndBitratesUseConsistentUnitsAndHandleZero`
- `apiCountsDistinguishZeroUnknownAndFractions`
- `publicationPlaceholdersCannotOverrideValidationWithRelativeText`
- `calendarDatesDoNotShiftAndTimestampsUseTheChosenTimezone`

### DownloadsTest

[Source](../../android/app/src/test/java/net/wingress/mobivious/DownloadsTest.kt) — Download identity, selection, persistence, export consent, progress and friendly codec/missing-metadata labels.

- `selectionsRequireMediaAndKeepExactIdentities`
- `repeatDownloadsCreateIndependentEntriesAndRoundTripAllAssets`
- `restrictedCatalogAndCombinedOrInvalidChoicesCannotBeSelected`
- `exportConsentBelongsToOnePendingDestinationAndSelection`
- `progressIncludesAllSelectedFilesButNotArtworkAndKeepsUnknownTotalsIndeterminate`
- `friendlyDownloadCodecNamesPreserveTrackMetadataAndSelectionKeys`
- `unknownDownloadCodecsDoNotConfuseContainersWithCodecsOrInventQuality`

### HistorySearchTest

[Source](../../android/app/src/test/java/net/wingress/mobivious/HistorySearchTest.kt) — History Search declared scenarios; exact cases are enumerated in the test catalog.

- `historyDatesStaySeparateFromPublicationAndRetainSavedMetadata`
- `unavailableHistoryRetainsIdsAndUnknownDates`
- `rollingGroupsAreDisjointAcrossYearAndLeapBoundaries`
- `organizedCalendarComesFromServerRatherThanDeviceClock`
- `oldServerArraysRetainViewingAndDeclareSearchUnsupported`
- `malformedOrganizedResponsesDoNotPretendToBeLegacyHistory`
- `mixedChannelResultsUseOriginalPageSizeForPagination`
- `scopedQueriesAreEncodedAndOnlySubscriptionsUseBearer`
- `historyRequestsOrganizedSearchAndPreservesExplicitEnd`
- `missingSubscriptionRoutesAndOldTokensExplainUpgradeWithoutLoggingOut`
- `scopedRequestsRejectCapturedContextsAfterAccountChanges`
- `delayedScopedReadsNeverReturnThePreviousAccountsResults`

### InstanceAccessTest

[Source](../../android/app/src/test/java/net/wingress/mobivious/InstanceAccessTest.kt) — Instance access, login headers and compressed responses, redirect credential stripping, cache isolation, stale contexts and recovery contracts.

- `discoveryDefaultsAndOnlyKnownCodesBecomeAccessErrors`
- `headersAreBoundToOriginExpiryAndCurrentContext`
- `redirectHopsStripBothSecretsAndPreserveRange`
- `gateDenialsNeverExpireAccountsOrUseFeedFallback`
- `loginGateAcceptsHeaderOrGzipBodyAndLeavesOtherResponsesReadable`
- `completionRechecksPassAndPersistsAcrossAccountsButNotInstances`
- `oldServersAreUnsupportedButOutagesAndRejectedPassesStayErrors`
- `lateDenialsAndCompletionsCannotChangeANewContext`
- `cachedFeedsAreAccountScopedAndUnavailableGatesNeverServeSnapshots`
- `accessErrorsAreExcludedFromAutomaticBufferRecovery`
- `onlyGateDrivenSameIdentityAuthenticationMayRetainPlayback`
- `queuedImageContextMarkersRejectNewAccountsBeforeSendingAndNeverReachTheWire`
- `supersededDenialsRetrySafeReadsOnceButNeverReplayWrites`
- `aFreshPassRejectionAfterSafeReadReplayStillRequiresVerification`
- `supersededReadRetriesAreBoundedAcrossRepeatedCompletions`
- `obsoleteDisabledDiscoveryCannotEraseAFreshPass`

### InvidiousCompatibilityTest

[Source](../../android/app/src/test/java/net/wingress/mobivious/InvidiousCompatibilityTest.kt) — Metadata-only playback, download catalog, Unicode title hashtag, search error and revision-aware identity regressions.

- `metadataOnlyVideoAndInvalidUrlsCannotBecomeMediaRequests`
- `captionOnlyAndEmptyCatalogsCannotStartDownloads`
- `titleHashtagsFollowWebBoundariesAndUnicode`
- `ageRestrictedSearchAndUnavailableVideoPreserveServerMessages`
- `nativeRevisionAndExplicitConfirmationAreSentOnlyForSupportedServers`

### LiveChatTest

[Source](../../android/app/src/test/java/net/wingress/mobivious/LiveChatTest.kt) — Live Chat declared scenarios; exact cases are enumerated in the test catalog.

- `availabilityIsOptionalAndExcludesLiveAndUpcoming`
- `chunkParsingValidatesEnvelopeAndRetainsKindsAndUnicode`
- `appearanceBoundsInvalidGeometryAndPreservesNativeDefaults`
- `besideWidthAllowsTenPercentAndSurvivesStorageWithoutChangingOtherDefaults`
- `channelIdsAreHiddenForNewSettingsAndExplicitOlderChoicesArePreserved`
- `filtersMatchIdsHandlesWordsAndSafeRegexCaseInsensitively`
- `importedUnsupportedPatternsAreSkippedAndDoNotRewritePreferences`
- `unchangedUnsupportedImportsCanStaySavedWhileOtherPreferencesChange`
- `chatFieldsNeverLeakIntoGeneralPreferencePatches`
- `requestsStartOnDemandAndUsePlayerPositionRatherThanWallTime`
- `offsetsDelayOrAdvanceChatAndClampPublicRequests`
- `continuationOverlapReplacementsRemovalsAndEndAreApplied`
- `prefetchStopsAheadAndSparseChunksContinue`
- `errorsKeepRowsAndRetryTheSameCursorAndUnavailableDoesNotRetry`
- `repeatedCursorsAndCyclesStopPagination`
- `suspendAndCloseStopRequestsButReopenReusesCachedRows`
- `eachOccurrenceStartsClosedEvenForTheSameVideoAndTimingRemainsPerVideo`
- `readingPositionFreezesUntilReturningToPlaybackAndWindowIsBounded`
- `recreationAndPanelRestorationPreserveManualReadingPosition`
- `replacementsKeepAManuallyScrolledWindowInTimestampOrder`
- `oldestSeekSegmentsAreEvictedAndReloaded`
- `continuationThrottleAndCancellationPreventEarlyOrHiddenRequests`
- `timingReadFromBeforeRecreationCannotReplaceTheNewRead`
- `cachePruningRequiresRefetchOutsideRetainedCoverage`
- `lateSeekAndOccurrenceResponsesCannotPublish`
- `lateTimingReadCannotOverwriteManualEditAndFailedWritesRetry`
- `failedTimingReadsRetryWithoutBecomingWrites`
- `accountAndInstanceChangesInvalidateEvenUncancellableResponses`
- `publicApiEncodesCursorsWithoutSendingAccountCredentials`
- `authenticatedApisUseDedicatedSparseWritesAndExplainOldScopes`
- `apiRejectsResponsesAfterContextChanges`

### NetworkReliabilityTest

[Source](../../android/app/src/test/java/net/wingress/mobivious/NetworkReliabilityTest.kt) — Network cache/cancellation/context isolation, invalid video metadata and explicit retry recovery, retained HTTP errors and empty write contracts.

- `invalidVideoResponsesAreActionableAndAnExplicitRetryCanRecoverWithoutPreviews`
- `videoHttpErrorsAndSuccessfulEmptyWritesKeepTheirExistingContracts`
- `explicitRefreshReportsFailuresWithoutDiscardingTheNormalOfflineFallback`
- `cancellingAResponseBodyReleasesTheCallAndDoesNotPublishOrCache`
- `oldSessionSuccessAndFailureCannotChangeSnapshotsOrOfflineStatus`
- `successfulHtmlDoesNotPoisonTheLastUsableFeed`

### OriginalTitlesTest

[Source](../../android/app/src/test/java/net/wingress/mobivious/OriginalTitlesTest.kt) — Original-title defaults, sparse preferences, concurrent/stale contexts, explicit API selection, account isolation, feed caches and RSS contracts.

- `defaultsRoundTripsAndSparsePatchesPreserveOtherSettings`
- `concurrentInitialReadsSharePreferenceFetchAndSuccessfulSaveWins`
- `failuresDefaultOnAndDoNotEraseConfirmedChoiceOrCrossContexts`
- `canceledAccountReadNeverLeaksIntoAnotherProfile`
- `failedInitialLookupDoesNotInvalidateAnAlreadyRunningSuccessfulRead`
- `allVideoReadsSelectExactlyOneChoiceAndUnrelatedRequestsStayUnchanged`
- `accountChoiceResolvesBeforePublicMetadataAndPatchUpdatesSubsequentReads`
- `offlineCacheAndRssKeepTitleSelectionsSeparate`

### PlaybackQueueTest

[Source](../../android/app/src/test/java/net/wingress/mobivious/PlaybackQueueTest.kt) — Playback Queue declared scenarios; exact cases are enumerated in the test catalog.

- `queueVisibilityRequiresAnActiveExplicitSessionRatherThanAnItemCount`
- `duplicatesAndOverlappingWindowsKeepLocalEdits`
- `removingCurrentRetainsItUntilCompletionAndFindsSuccessor`
- `navigationSkipsUnavailableHiddenAndRemovedOccurrences`
- `previousAndFiniteEndDoNotWrapImplicitly`
- `mixPagesFollowQueuedTailAndFinitePagesPrecedeIt`
- `mixContinuationAddsOccurrencesAndRejectsEmptyOrRepeatedWindows`
- `resolvingInitialSourceKeepsPlayNextAfterTheSelectedOccurrence`
- `previousLoadsMissingWindowsAndRecommendationsReevaluateBlocking`
- `allWebAutoplayCombinations`
- `repeatWrapDoesNotJumpAcrossUnloadedMiddlePages`
- `linksKeepContextNormalizeIndexesAndRejectOtherHosts`
- `nextAndLoopDefaultsAndSparseSharedDeltas`
- `publicPrivateAndMixEndpointsAndCredentials`
- `creationAndFailedSaveRetryUseSamePlaylistAndStableRemovalId`
- `staleReadsAndWritesDoNotReachNetwork`
- `delayedResponseIsRejectedAfterReturningToSameAccountAndInstance`

### PlaybackStatisticsTest

[Source](../../android/app/src/test/java/net/wingress/mobivious/PlaybackStatisticsTest.kt) — Load-byte deduplication, visibility/stall exclusions, bounded history, frame/buffer calculations, JSON allowlist and session reset tests.

- `loadBytesUseCumulativeDeltasAndCompletedTransferTime`
- `unknownAndTerminalTasksCannotAddBytesOrInvalidSpeeds`
- `observationExcludesHiddenTimeAndClosesAnActiveStall`
- `startupPauseSeekAndErrorDoNotCountAsStalls`
- `graphHistoryHasGapsAndIsBoundedByAgeAndCount`
- `buffersAndFramesHandleUnknownZeroAndBackwardsValues`
- `exportedSnapshotHasAllowlistedFieldsAndExplicitAvailability`
- `closingTheSessionResetsVisibilityButNewSourceMeasurementsKeepItEnabled`

### PlaybackSyncTest

[Source](../../android/app/src/test/java/net/wingress/mobivious/PlaybackSyncTest.kt) — Playback journal persistence/coalescing, ownership, settings, stale responses, authentication and virtual-time retry/reconnect regression coverage.

- `journalCoalescesPositionsPreservesCompletionAndSurvivesRecreation`
- `intermediateServersOnlyReceiveCompletionAndLegacyServersOnlyReceiveVisits`
- `oldAcknowledgementCannotEraseNewerSeek`
- `accountInstanceAndTokenChangesKeepOwnershipWithoutCredentialsInJournal`
- `confirmedSettingsAndRemovalDiscardOnlyTheAppropriateFields`
- `resumeUsesRemoteIncludingMissingPositionAndNeverOverwritesPendingProgress`
- `optionalAuthenticationFailuresPauseWithoutExpiringThePlaybackOwner`
- `serverPreferenceChangesAreRecheckedBeforeRestartedUploads`
- `streamedProgressSupersedesDownloadProgressAndHistoryClearCannotResurrectIt`
- `reconnectRefreshesPreviouslyUnknownSettingsEvenWithoutPendingActivity`
- `delayedRemoteResumeLosesToANewerLocalSeek`
- `delayedRemoteResumeCannotOverwriteANewerAcknowledgedCompletion`
- `stalePreferenceReadCannotReenableSyncAfterANewerSave`
- `delayedSnapshotCannotEraseAnAlreadyAcknowledgedUpload`
- `pendingHistorySurvivesRepositoryRestartAndDisabledUnsentHistoryDisappears`
- `reconnectRetriesSettingsFailuresWithoutPendingActivity`
- `coordinatorBackoffSurvivesCheckpointsAndReconnectWakesIt`

### PlaybackVisibilityTest

[Source](../../android/app/src/test/java/net/wingress/mobivious/PlaybackVisibilityTest.kt) — Playback Visibility declared scenarios; exact cases are enumerated in the test catalog.

- `visiblePlaybackAndBufferingKeepAwakeEvenWithoutAdvancingFrames`
- `pauseIdleCompletionAndErrorsAllowScreenTimeout`
- `audioOnlyModeAllowsTimeoutAndReturningToVideoRestoresWake`
- `hiddenPlaybackAllowsTimeoutAndVisibilityRestoresWake`
- `closedMissingAndStaleMediaCannotHoldTheScreenAwake`
- `liveDelayUsesSafeStartAndRequiresASeekableWindow`
- `scrubKeepsBroadcastTimeWhenWindowMovesAndClampsExpiredTargets`

### PlayerGesturesTest

[Source](../../android/app/src/test/java/net/wingress/mobivious/PlayerGesturesTest.kt) — Player Gestures declared scenarios; exact cases are enumerated in the test catalog.

- `directionsAreLockedToTheDominantAxisAndUnsupportedSwipesHaveNoAction`
- `verticalDistanceAndDirectionalFlingThresholdsAreIndependentOfViewport`
- `fullscreenRequires120DpRegardlessOfSpeedAndRejectsTopEdgeStarts`
- `sidewaysDismissalWorksInEitherDirectionAndRequires35PercentOrADirectionalFling`
- `fullscreenCollapsesToWatchBeforeWatchCollapsesToMini`
- `fullscreenWaitsForReleaseAndOnlyCompletedSwipesAnimate`
- `interruptedFullscreenGestureCannotFinishLater`
- `completedAndCanceledDragsSettleWithoutClosingOrLosingPresentation`
- `interruptionAndNavigationCancelAnInFlightDismissal`
- `reversingRestoreOrCollapseKeepsTheDisplayedFractionAndPresentation`

### PlaylistRssTest

[Source](../../android/app/src/test/java/net/wingress/mobivious/PlaylistRssTest.kt) — Playlist Rss declared scenarios; exact cases are enumerated in the test catalog.

- `allSubscriptionFormatsUseTheirMimeTypeAndKeepExistingFormatsAvailableOnOlderServers`
- `subscribedNativePlaylistIsReadOnlyAndRetainsSourcePrivacy`
- `typedSearchPreservesMixSeedsAndSendsNoVideoFilters`
- `channelPlaylistContinuationAndSortingAreEncoded`
- `subscribeAndUnsubscribeUseDedicatedRoutesWithoutDeletingTheSource`
- `ownerUpdatesReachDetailsAndAuthenticatedMixesPreserveTheirSeed`
- `rssLinksUseSelectedInstanceAndRejectPrivateOrForeignUrls`
- `rssAndXmlExportsNeverPutTheNativeTokenIntoTheSharedContent`
- `staleReadsAreDiscardedAfterAnAccountChange`
- `missingEndpointsAndOldScopesGiveSeparateExplanations`

### PreferencesTest

[Source](../../android/app/src/test/java/net/wingress/mobivious/PreferencesTest.kt) — Preferences declared scenarios; exact cases are enumerated in the test catalog.

- `legacyCommentSourcesNormalizeWithoutRewritingUnrelatedPreferences`
- `seekIntervalsRoundTripAndStaySparseForAccountsAndGuests`
- `codecPreferencesRoundTripAndProduceSparseAccountPatches`
- `webPreferencesParseAndRoundTrip`
- `sparseDeltasPreserveOtherSettingsAndNestedSponsorBlock`
- `captionsUsePriorityAndAvailableTracks`
- `homeAndNavigationKeepSupportedDestinationsReachable`
- `nativeHomepageChangesPreserveTheWebsiteFeedMenu`
- `malformedPreferencesHaveUsableDefaults`
- `feedAndHistoryRespectServerPageSizesAndNotificationFilter`
- `streamProxyPreferenceReachesVideoApiAndSharedPatchesStaySparse`

### SearchAssistanceTest

[Source](../../android/app/src/test/java/net/wingress/mobivious/SearchAssistanceTest.kt) — Search assistance history, isolation, debounce, cancellation, failures and public API contracts.

- `recentsTrimBoundDeduplicateAndExcludeLinks`
- `entryCancelSubmitAndProfilePersistenceAreIndependent`
- `debounceCancellationAndOlderResponsesCannotReplaceTheDraft`
- `failuresAndOptOutNeverPreventManualSubmission`
- `suggestionsUseTheInstanceRegionAndNoAuthorization`

### SeekAccumulatorTest

[Source](../../android/app/src/test/java/net/wingress/mobivious/SeekAccumulatorTest.kt) — Seek Accumulator declared scenarios; exact cases are enumerated in the test catalog.

- `everyIntervalIsCapturedPerBatchIncludingReversalsAndClipBounds`
- `repeatedTapsKeepFrozenPositionAndExtendDeadline`
- `oppositeDirectionReplacesRatherThanSubtractsAndRetainsAnchor`
- `pausedPlaybackStaysPausedAndTargetsAreBounded`
- `cancellationAndMediaReplacementCannotCommitStaleSeeks`

### SeekPreviewTest

[Source](../../android/app/src/test/java/net/wingress/mobivious/SeekPreviewTest.kt) — Storyboard and seek-preview rules, virtual-clock download throttling, cache reuse, clip offsets, failures and cancellation.

- `highestResolutionAndClipEditorTrackSelectionAreIndependent`
- `cueBoundariesClipOffsetsEndClampAndCropBoundsAreExact`
- `vttRejectsForeignAssetsInvalidTimesAndInvalidRectanglesAndSortsCues`
- `indexLoadingIsLazyAndCachedSheetCropsFollowEveryTap`
- `tapTimerDownloadsOnlyTheNewestTargetAt250Milliseconds`
- `tapBurstsShareTheirDownloadTimerAndFinishingDropsQueuedDownloads`
- `draggingBypassesTapTimerAndDoesNotRedownloadTheSameSheet`
- `cachedFramesCanChangeWhileAnotherSheetIsDownloadingAndLateSheetsCannotReplaceThem`
- `manyChangesDuringOneDownloadAreDeduplicatedAndUseTheLatestCrop`
- `newOccurrenceAndDisabledBindingRejectLateImagesEvenFromUncancellableLoads`
- `clipPreviewSelectsTheSourceFrameAndFailuresDoNotLoop`
- `playerAndClipEditorShareCompletedIndexesButSeparateInstancesDoNot`
- `temporarilyDisablingPreviewsDoesNotResetTheTapBudgetButANewOccurrenceDoes`
- `failedIndexesRetryOnTheNextInteractionWithoutLoopingWithinTheCurrentOne`

### SessionTimelineTest

[Source](../../android/app/src/test/java/net/wingress/mobivious/SessionTimelineTest.kt) — Session Timeline declared scenarios; exact cases are enumerated in the test catalog.

- `hlsVodCanBecomeASessionPlaylistWithoutInventingLiveState`
- `liveWindowTimingAndConfigurationStayIntact`
- `queueMetadataProducesValidSessionDurationsAtNumericBoundaries`

### SponsorBlockTest

[Source](../../android/app/src/test/java/net/wingress/mobivious/SponsorBlockTest.kt) — Sponsor Block declared scenarios; exact cases are enumerated in the test catalog.

- `defaultsAndMalformedPreferenceFallbacks`
- `rangesFilterBadEntriesDeduplicateAndSort`
- `channelInputAcceptsOnlyCanonicalPaths`
- `inheritancePreservesFalseAndGlobalColors`
- `sparseCategoryAndChannelPatch`
- `autoMergesTouchingAndOverlappingRangesAndReplaysManually`
- `manualOverlapOffersEarliestEndAndDismissResetsAfterLeaving`
- `markerAndDisabledModesNeverSeekOrPrompt`
- `clampsDurationAndWaitsForKnownDuration`
- `sessionResetAndSettingsUpdatesHaveDistinctReplaySemantics`
- `playbackStateRoundTripRetainsActiveAndNotice`
- `publicSegmentRequestHasNoCredentialsAndPropagatesFailure`
- `staleAccountContextPreventsRequest`

### StreamControlsTest

[Source](../../android/app/src/test/java/net/wingress/mobivious/StreamControlsTest.kt) — Stream Controls declared scenarios; exact cases are enumerated in the test catalog.

- `parsesOptionalMetadataAndNumericStrings`
- `detailsRetainAdaptiveAndProgressiveFormats`
- `duplicateAudioItagsUseLanguageAndStableVariant`
- `ranksResolutionThenFpsThenBitrateAndShowsCodecAndNumericRates`
- `qualityDefaultsMatchWebIncludingUnavailableLowResolution`
- `onlySupportedRepresentationsAreOffered`
- `explicitSelectionAndAutoAreIndependentOfAdaptiveSelectedFlags`
- `reloadMatchesIdentityAndRejectsVanishedOrAmbiguousRepresentations`
- `originalStableDubbedAndUnlabeledAudioRemainSelectable`
- `audioTiersAndFileSizeUseKnownValuesOnly`
- `explicitDubMetadataTakesPrecedenceOverManifestDefaultRole`
- `originalMarkerFromEitherSourceOverridesNonDefaultMetadata`
- `explicitDubRoleOverridesDefaultMetadataWithoutAnAlternateRole`
- `sabrAutoPrefersSupportedAv1WithoutChangingDashOrExplicitChoices`
- `smallMenuGroupsRetainEveryRepresentationIncludingDuplicates`
- `largeMenusKeepCodecExtremesWithoutPruningTheFullCatalog`
- `equalExtremesUseOriginalOrderAndUnknownRatesDoNotBecomeLowVariants`
- `spareMenuSlotsPreferNamedOtherCodecsAlphabetically`
- `menuGroupsUseRoundedFpsAndSeparateResolutions`
- `presetsPickResolutionBeforeCodecAndRespectHighestAndLowestRanking`
- `autoModeSurvivesSingleCodecCandidateAndNewerChoicesReplaceManualState`
- `reloadMatchesVideoIdentityAndVanishedManualChoicesReturnToCapturedDefaults`

### SubscriptionsTest

[Source](../../android/app/src/test/java/net/wingress/mobivious/SubscriptionsTest.kt) — Subscriptions declared scenarios; exact cases are enumerated in the test catalog.

- `channelNamesSortIgnoringCaseAndEqualNamesKeepDistinctIds`
- `searchMatchesNameSubstringsImmediatelyWithoutSearchingOtherFields`
- `refreshKeepsLoadedChannelsAndQueryThroughErrorsAndRetry`
- `newestRefreshWinsEvenWhenCanceledTransportFinishesLate`
- `accountServerAndGenerationChangesClearChannelsQueryAndLateErrors`
- `guestRefreshMakesNoAuthenticatedRequest`
- `duplicateTapsAreBlockedAndConfirmedChangeSurvivesRefreshFailure`
- `failedWriteRetainsMembershipAndAllowsRetryWithoutGuessingUnknownState`
- `oldAccountWriteCannotRepopulateChannelsOrErrorsAfterReset`
- `allSortsUseTheirOwnMetricAndBreakTiesByNameAndId`
- `shortcutsUseRelevanceRegardlessOfDirectorySortAndSearch`
- `sortChoicePersistsWithoutFetchAndSurvivesFailureAndLegacyFallback`
- `directoryParserAcceptsZeroAndUnknownButRejectsMalformedStats`
- `directoryApiRequestsStatsAndOnlyFallsBackForMissingHistoryPermission`
- `subscriptionApiUsesCapturedBearerContextForReadsAndChanges`
- `apiRejectsResponsesFromAFormerSessionAndRejectsStaleWritesBeforeSending`

### VideoGeometryTest

[Source](../../android/app/src/test/java/net/wingress/mobivious/VideoGeometryTest.kt) — Video Geometry declared scenarios; exact cases are enumerated in the test catalog.

- `pinchKeepsFocusClampsPanAndResetsAtFit`
- `watchResizingInterpolatesFittedHeightsAndLeavesSmallerVideosAlone`
- `commentsOverrideResizingAndProgressStaysWithinBounds`
- `portraitVideosUseMoreWatchSpaceAndRespectCommentsCap`
- `squareAnamorphicUnknownAndInvalidDimensionsRemainUsable`
- `pipUsesTheActualRatioWithinPlatformLimits`

### VideoInformationTest

[Source](../../android/app/src/test/java/net/wingress/mobivious/VideoInformationTest.kt) — Video Information declared scenarios; exact cases are enumerated in the test catalog.

- `disclosureAndPremiereCardRequireExplicitMetadata`
- `suppliedMetadataPreservesFalseZeroAndMusicCredits`
- `oldAndMalformedOptionalFieldsRemainUnknown`

### VideoViewCountsTest

[Source](../../android/app/src/test/java/net/wingress/mobivious/VideoViewCountsTest.kt) — View-count parsing, zero/unknown/approximate precision, legacy text, numeric validation, collection request counts and clip/queue round trips.

- `knownCountsKeepZeroPrecisionAndExplicitUnits`
- `malformedValuesAndAmbiguousLiveCountsStayHidden`
- `legacyTextIsDisplayOnlyAndNumericCountsWin`
- `countHandoffsAndClipSerializationRetainValuesWithoutInventingPrecision`
- `collectionResponsesKeepCountsWithoutExtraMetadataRequests`

### WatchPlayerScrollTest

[Source](../../android/app/src/test/java/net/wingress/mobivious/WatchPlayerScrollTest.kt) — Watch Player Scroll declared scenarios; exact cases are enumerated in the test catalog.

- `first24DpScrollTheListThenEveryConsumedDpChangesHeightByOneDp`
- `crossingTheTopRegionLeavesTheCorrectRemainderForTheList`
- `upwardBrowsingOnlyExpandsWhenReturningNearTheTop`
- `viewportClampingCannotRestartOrReverseResizing`
- `flingLimitsAndReversalsUseTheCurrentHeightRange`
- `normalizedProgressAndLegacyActivityStateRestore`

### WatchedStateTest

[Source](../../android/app/src/test/java/net/wingress/mobivious/WatchedStateTest.kt) — Watched State declared scenarios; exact cases are enumerated in the test catalog.

- `historyRevisionAdvancesForRepeatWatchesButNotPlaybackPositions`
- `snapshotParsesIndependentStateAndRejectsMalformedEntries`
- `savedPositionsUsePartialBarsEvenNearTheEnd`
- `historyMembershipAndProgressHaveDistinctAccessibleDescriptions`
- `liveAndUnknownDurationsNeverInventPartialProgress`
- `bulkApiUsesExistingBearerContractWithoutCookies`
- `staleApiContextsCannotSendHistoryOrPositionRequests`
- `refreshCoalescesWhileKeepingExistingIndicatorsAndRetainsThemAfterFailure`
- `failedInitialReadDoesNotPreventAutomaticUpdatesOrSuccessfulRetry`
- `delayedReadCannotUndoNewHistoryAndPositionWrites`
- `changedAccountsClearImmediatelyAndCanRefreshBeforeOldResponseFinishes`
- `historyRemovalAndClearingWinAgainstOlderBulkSnapshots`
- `readDuringPendingPositionWriteKeepsTheLatestDeviceProgress`
- `guestsUseOnlyTheirScopedDevicePositionsAndNeverCallAccountApis`
- `guestCompletionRemovesProgressWithoutCreatingWatchedHistory`
- `accountCompletionRetainsWatchedBadgeAndUsesPositionDelete`
- `historyRemovalKeepsPlaybackPositionAndOnlyDeletesHistory`
- `clearHistoryRemovesBothKindsOfStateAndDropsPreviouslyQueuedSaves`
- `disabledResumeHidesProgressButKeepsRecordedHistory`
- `disablingResumeDuringWriteCannotRestoreDeviceProgress`
- `failedHistoryMutationsLeaveIndicatorsIntactAndFailedPositionKeepsLocalFallback`
- `failedDeviceClearPreservesProgressAndCanRetryWithoutStoppingObservers`

### PlaybackPlanTest

[Source](../../android/app/src/test/java/net/wingress/mobivious/player/sabr/PlaybackPlanTest.kt) — Playback resolution order, one attempt per path, terminal access and restriction failures, notices and cancellation.

- `automaticAndCompanionOnlyNeverProbeWhenStandardIsAvailable`
- `automaticLiveRequiresHlsToSkipDiscovery`
- `unavailableOrUnsupportedSabrIsAttemptedOnceAndOnlyFallsBackToUsableStreams`
- `restrictionsStopBothPathsAndPreserveServerNotices`

### SabrMediaTest

[Source](../../android/app/src/test/java/net/wingress/mobivious/player/sabr/SabrMediaTest.kt) — Scoped proxy, cancellation, indexed timelines, buffered ranges, compatible renewal and opt-in live AAC, H.264 and VP9 decoding.

- `liveMedia`
- `webmMedia`
- `boundsRedirectsRejectsHttpRedirectAndCancelsBlockedBody`
- `timelineUsesIndexedDurationsAndAdvertisesOnlyFullyBufferedSegments`
- `renewalBudgetSpansInitializationAndLaterSegments`
- `renewalRejectsChangedInitializationBeforeLoadingAnotherSegment`

### SabrProbe

[Source](../../android/app/src/test/java/net/wingress/mobivious/player/sabr/SabrProbe.kt) — JVM probe for metadata eligibility and cancellation around shared VISIONOS discovery.

Test support/helper file; no declared `@Test` methods.

### SabrProbeTest

[Source](../../android/app/src/test/java/net/wingress/mobivious/player/sabr/SabrProbeTest.kt) — Synthetic discovery, credential isolation, access failures, cancellation and opt-in live checks.

- `liveDiscovery`
- `discoveryScopesCredentialsAndRetainsCandidate`
- `rejectsInvalidCandidates`
- `proxyFailuresStopDiscoveryAndRedactBodies`
- `deadlineAndOwnerChangesCancelPendingCalls`

### SabrTracksTest

[Source](../../android/app/src/test/java/net/wingress/mobivious/player/sabr/SabrTracksTest.kt) — Rendition grouping, audio metadata, decoder capabilities, WebVTT final cue timing and live manifest/proxy constraints.

- `groupsAdaptiveVideoAndPreservesAudioIdentityAndEscapedLabels`
- `sidecarMarksLatestCueEndEvenWhenSeekOutputsEarlierCuesLast`
- `liveOnlyPrefersHlsThenFallsBackToDashAndRejectsForeignSources`
- `liveMediaKeepsSignedPathAndRebuildsProxyControls`

### SabrWebmTest

[Source](../../android/app/src/test/java/net/wingress/mobivious/player/sabr/SabrWebmTest.kt) — Scaled WebM cue positions, open last range, missing duration, truncation and ordering checks.

- `scaledCuesUseSegmentRelativePositionsAndOpenLastRange`
- `rejectsMissingDurationTruncatedCuesAndNonIncreasingRanges`

### UmpReaderTest

[Source](../../android/app/src/test/java/net/wingress/mobivious/player/sabr/UmpReaderTest.kt) — Interleaved UMP, invalid framing, MP4 indexing, format matching and control state fixtures.

- `splitFramesWithInterleavedTracksAndRealIndex`
- `wrongSequenceModificationOrTagsCannotMatch`
- `invalidLengthsTruncationMissingEndsAndTerminalErrorsFailClosed`

### AppThemeTest

[Source](../../android/app/src/test/java/net/wingress/mobivious/ui/AppThemeTest.kt) — All twelve palettes: exact opaque neutral roles and enabled text/control-boundary contrast.

- `everyEnabledTextAndBoundaryRolePassesInAllTwelvePalettes`
- `accentsNeverChangeNeutralSurfacesAndUnknownIdsResolveBlue`

### AppWindowLayoutTest

[Source](../../android/app/src/test/java/net/wingress/mobivious/ui/AppWindowLayoutTest.kt) — Contiguous viewport selection around vertical/horizontal occluding hinges and resized windows.

- `verticalHingeUsesLargerContiguousPane`
- `horizontalHingeAndResizedWindowsStayClear`
- `FlatWindowUsesWholeViewport`
- `keyboardCanMoveAnOccludedEditorToTheClearPane`
- `ordinaryWindowsKeepTheirExistingImeInsetOwner`

### PreferenceSaveControllerTest

[Source](../../android/app/src/test/java/net/wingress/mobivious/ui/PreferenceSaveControllerTest.kt) — Automatic-save ordering, newer intent preservation, debounce, retry/revert and context isolation.

- `rapidCaptionEditsAndResetKeepTheLatestWholeStyleAndRetryTheFailedSave`
- `slowResponseNeverOverwritesNewerIntentAndIndependentFieldsRemainOrdered`
- `failuresKeepIntentRetryUsesLatestAndRevertDoesNotWrite`
- `invalidTextNeverReachesSinkAndBlurOrBackgroundFlushesValidDebounce`
- `contextSwitchDiscardsSensitiveIntentsAndLateResultsCannotPublish`
- `returningToConfirmedValueWhileAnOlderWriteRunsStillRestoresIt`
- `anOlderFailureCannotTurnTheNewerQueuedValueIntoAnError`
- `revertingInvalidOrUnsentTextDoesNotSendItDuringLifecycleFlush`

## Android device tests

### AccountNavigationSmokeTest

[Source](../../android/app/src/androidTest/java/net/wingress/mobivious/AccountNavigationSmokeTest.kt) — Account Navigation Smoke declared scenarios; exact cases are enumerated in the test catalog.

- `autofillSignInTargetsBothFieldsRegardlessOfFocus`
- `autofillSignupKeepsNewPasswordsAndConfirmationSeparate`
- `autofillHintsAndSecretsResetWhenSwitchingAuthenticationModes`
- `delayedAccountPreferencesKeepThePageOpenedWhileTheyLoad`
- `delayedAccountPreferencesApplyDefaultHomeWithoutNavigation`
- `delayedAccountPreferencesKeepExplicitDiscoveryAndPlayback`
- `fourRootsGuestSettingsAndSearchCancellationAndReturn`
- `contextualSignupReturnsToLibraryAndCredentialChangesRetainSignIn`
- `sessionsTokenCreationAndDeletionConfirmation`
- `realPortraitAndOtherShapesUpdateSizingFullscreenAndPipWithoutRestart`
- `decodedQueueShapeChangesAndActivityRecreationKeepTheServicePlayer`

### ActionControlsPresentationTest

[Source](../../android/app/src/androidTest/java/net/wingress/mobivious/ActionControlsPresentationTest.kt) — Action Controls Presentation declared scenarios; exact cases are enumerated in the test catalog.

- `nestedOverflowClosesBeforeActionAndBackDoesNotActivateParent`
- `openMenuResetsAcrossEntityAndAccountChanges`
- `selectorKeepsLabelAndValueAndCannotOpenWhileDisabled`
- `darkNarrowLayoutKeepsControlsAccessibleAtDoubleFontSize`
- `lightWideLayoutKeepsControlsAccessibleAtDoubleFontSize`

### AiFilterSmokeTest

[Source](../../android/app/src/androidTest/java/net/wingress/mobivious/AiFilterSmokeTest.kt) — Ai Filter Smoke declared scenarios; exact cases are enumerated in the test catalog.

- `guestCanEditWhilePausedSaveEnableAndPauseWithoutLosingChoices`
- `fullyHiddenSearchPageStillLoadsTheNextUnfilteredPage`
- `warningsRenderAcrossThemesAndTextOnlyWithoutFetchingOriginalImages`
- `accountLibraryScopedSearchClipsAndQueueOnlyReplaceAndPreserveOccurrences`
- `backgroundAutoplaySkipsHiddenRecommendationsAndDirectPlaybackStillWorks`
- `unavailableServerExplainsCompatibilityAndKeepsVideoCardsAccessible`
- `failedAccountSaveRetainsDraftAndListStatusExplainsStaleData`

### AnnotationsViewingSmokeTest

[Source](../../android/app/src/androidTest/java/net/wingress/mobivious/AnnotationsViewingSmokeTest.kt) — Decoded 360 directions, annotations, projection/menu metadata, More lifecycle, guest/account defaults and offline/PiP behavior.

- `moreStartsCollapsedRestoresWithinTheSheetAndResetsOnReopenAndNewOccurrence`
- `vrMenuUsesMetadataWhenAutomaticViewingIsOffOrRenderingFails`
- `equirectangularDecodedDirectionsDragRecenterAndCaptions`
- `eacDecodedDirectionsMatchIndependentFfmpegConversion`
- `viewingSurvivesFullscreenRecreationAndResetsForNextOccurrence`
- `annotationsRenderDismissSeekSuspendAndRestoreWithoutAffectingPlayback`
- `unavailableEmptyAndDelayedArchivesStayIsolatedAndRetryable`
- `annotationAndVrDefaultsPersistForGuestsAndSyncAsSparseAccountChanges`
- `clipAnnotationTimingAndActionsUseAbsoluteSourceTime`
- `miniPipBackgroundAndOfflineKeepProjectionAndSuspendAnnotations`

### AppControlPresentationTest

[Source](../../android/app/src/androidTest/java/net/wingress/mobivious/AppControlPresentationTest.kt) — Large-text/RTL control, icon-bearing menu, player More restoration and two-line download-label presentation.

- `subscriptionStateAndExplicitActionRemainClearWithLargeText`
- `settingsToolbarAndSegmentedControlsFitNarrowLargeTextAndKeepRowsReachable`
- `actionMenusKeepLabelsTargetsAndDisabledActionsAtLargeTextInBothDirections`
- `playerMoreAndDownloadLabelsRemainReadableAndRestoreAtNarrowLargeText`

### AppFoundationTest

[Source](../../android/app/src/androidTest/java/net/wingress/mobivious/AppFoundationTest.kt) — Native caption window transparency and dialog Back/cancel behavior. Exact cases appear in the test catalog.

- `nativeCaptionsIgnoreBlackCueWindowsAndBackgroundSpans`
- `pressCancellationAndRapidRepetitionKeepOneSemanticAction`

### AppNavigationTestActions

[Source](../../android/app/src/androidTest/java/net/wingress/mobivious/AppNavigationTestActions.kt) — Shared native root/search navigation, automatic-save flush and viewport test actions. Exact cases appear in the test catalog.

Test support/helper file; no declared `@Test` methods.

### AppSmokeTest

[Source](../../android/app/src/androidTest/java/net/wingress/mobivious/AppSmokeTest.kt) — App playback journeys including displayed HTTP/empty-metadata failure recovery with queue identity and autoplay/paused intent retained. Checks metadata-only failure and recovery using Companion only.

- `failedInitialPlaybackRetryPreservesAutoplayAndPausedIntent`
- `missingNativeStreamsShowActionableErrorAndRetryWhenCompanionReturns`
- `refusedInstanceManifestOffersMetadataRetry`
- `expandedTitleHashtagOpensNativeResults`
- `repeatedRecommendationsRenderOnceAndKeepPlaybackUsable`
- `unifiedControlsGesturesAndFullscreen`
- `refreshPreservesPausedAndPlayingSettings`
- `hlsExplicitResumeCaptionsAndAudioOnly`
- `musicStreamIgnoresGuestAndAccountPositionsButHonorsTimestampsAndRetry`
- `accountBrowsingAndServicePlayback`

### AppThemePresentationTest

[Source](../../android/app/src/androidTest/java/net/wingress/mobivious/AppThemePresentationTest.kt) — Twelve appearance/accent galleries, retained edit/menu state and local preference migration. Exact cases appear in the test catalog.

- `twelvePalettesRenderOpaqueComponentsAndKeepMenusAndFocusedEdits`
- `appearanceIgnoresRetiredVisualPreferencesAndKeepsAccent`

### AppUiSmokeTest

[Source](../../android/app/src/androidTest/java/net/wingress/mobivious/AppUiSmokeTest.kt) — Integrated opaque browse, watch, tools and account return journeys. Exact cases appear in the test catalog.

- `directFeedsAndTopSearchPreserveTheirOrigin`
- `youOwnsGuestSettingsAndAppearance`
- `opaqueSurfacesKeepActionsReachableAcrossLightAndDarkPages`
- `systemAppearanceUsesNeutralSurfacesAndHonorsAnExplicitLightChoice`
- `watchPreservesFourAspectRatiosAndPlaybackThroughMiniSearchAndSettings`
- `wideRailAndLargeTextRemainReachable`
- `systemReducedMotionKeepsNavigationAndMinimizationUsable`
- `guestTitleContributionReturnsToWatchAfterSignInCancellation`
- `miniPlayerExposesRetryAfterARealStreamFailureWithoutLosingItsOccurrence`
- `watchActionsPanelsAndFullscreenRemainUsableAcrossAppearances`
- `watchNarrowLargeTextAndWideLayoutsKeepActionsReachable`

### AppWindowPresentationTest

[Source](../../android/app/src/androidTest/java/net/wingress/mobivious/AppWindowPresentationTest.kt) — Physical usable-pane bounds in LTR/RTL and native opaque control drawing on a software Canvas in both appearances. Exact methods appear in the test catalog.

- `usablePaneKeepsPhysicalBoundsWhenLayoutDirectionChanges`
- `nativeControlsDrawIntoASoftwareCanvasInBothAppearances`

### AvatarsPresentationTest

[Source](../../android/app/src/androidTest/java/net/wingress/mobivious/AvatarsPresentationTest.kt) — Avatars Presentation declared scenarios; exact cases are enumerated in the test catalog.

- `darkLargeFontHeaderAndAuthorKeepOneNavigationAction`
- `lightThinModeSuppressesHeaderSubscriptionCommentAndHeartImages`
- `subscriptionCommentsAndCompactAuthorUseTheirIntendedSizes`
- `narrowWatchIdentityAtLargeFontKeepsSubscribeBelowTheAuthor`

### AvatarsSmokeTest

[Source](../../android/app/src/androidTest/java/net/wingress/mobivious/AvatarsSmokeTest.kt) — Avatars Smoke declared scenarios; exact cases are enumerated in the test catalog.

- `browsingChannelHeaderAndWatchReuseImagesWithoutExtraMetadataLookups`
- `channelHeaderHasAFlatThemeBackgroundWithBannerMissingBannerAndThinMode`
- `commentsRepliesAndCreatorHeartsDisplayAvatars`
- `subscriptionsHistoryAndPlaylistCreatorsUseExistingPayloads`
- `thinModeMakesNoAvatarRequestsAndFailuresKeepAuthorsUsable`

### BufferRecoverySmokeTest

[Source](../../android/app/src/androidTest/java/net/wingress/mobivious/BufferRecoverySmokeTest.kt) — Real failed DASH preparations, automatic/manual recovery, preserved tracks and intent, cancellation, live edge, short HLS DVR and clip boundaries.

- `initialFailureAutomaticallyRecoversWithoutMetadataRefetch`
- `initialPausedFailureRemainsPausedAfterAutomaticRecovery`
- `httpLoadRetriesFinishBeforeAutomaticBufferRecovery`
- `threeFailuresExposeManualControlsAndManualRefreshStartsAFreshBudget`
- `automaticRefreshPreservesExactTracksCaptionsSpeedPositionAndAudioOnly`
- `closeAndVideoReplacementCancelPendingRecovery`
- `shortHlsWindowScrubsAndGoesLiveWhilePaused`
- `expiredPausedHlsPositionResumesAtLive`
- `liveStartupRecoverySeeksToTheLiveEdge`
- `clipRecoveryKeepsRelativePositionAndBoundaries`

### CaptionAppearancePresentationTest

[Source](../../android/app/src/androidTest/java/net/wingress/mobivious/CaptionAppearancePresentationTest.kt) — Native caption text/background/window pixels, transparent reset and large RTL multiline preview.

- `explicitColorsAndWindowsRenderAndResetRemovesTheBoxes`
- `transparentTextAndLargeRtlMultilinePreviewRemainUsable`

### CaptionsSmokeTest

[Source](../../android/app/src/androidTest/java/net/wingress/mobivious/CaptionsSmokeTest.kt) — Decoded caption cues and painted text, selection, gaps, reload/recreation, shared editing, failures, fullscreen and offline playback. Waits for caption drawing after cue delivery in preview.

- `decodedCaptionsPaintAndSurviveLanguageOffGapsRefreshRetryAndRecreation`
- `appearanceEditorIsSharedAndChangesPreservePlaybackAndSelection`
- `networkErrorsAreReportedForCaptionsAndRetryRecovers`
- `hlsProgressiveFullscreenAndOfflineUseTheSameVisibleStyle`
- `miniPlayerAndPipRetainCaptionCuesAndAppearance`
- `clipPreviewInheritsSelectedLanguageAndUsesTheSharedStyle`

### ChannelControlsPresentationTest

[Source](../../android/app/src/androidTest/java/net/wingress/mobivious/ChannelControlsPresentationTest.kt) — Adaptive channel sorting, inline search focus/blur, draft restoration, selection and explicit submission checks.

- `emptySearchCollapsesOnBlurButDraftAndSubmittedQueriesRemain`
- `sortingAdaptsWhileFocusedAndKeepsTheQueryAndSelection`
- `restoredDraftStaysExpandedAndClearReturnsToTheSearchIcon`
- `sortPillsUseSmallerLabelsThanPageTabsAndKeepTheirTouchTargets`

### ChannelDescriptionPresentationTest

[Source](../../android/app/src/androidTest/java/net/wingress/mobivious/ChannelDescriptionPresentationTest.kt) — Channel Description Presentation declared scenarios; exact cases are enumerated in the test catalog.

- `completeTextScrollsToTheFinalLineAndCloseAndBackKeepTheChannelPage`
- `narrowDarkLargeFontSheetKeepsItsCloseButtonAndAllTextAccessible`
- `blankDescriptionsHaveNoReadButton`
- `shortDescriptionsAlsoOpenAndTheSheetCanBeSwipedAway`

### ChannelSmokeTest

[Source](../../android/app/src/androidTest/java/net/wingress/mobivious/ChannelSmokeTest.kt) — Channel Smoke declared scenarios; exact cases are enumerated in the test catalog.

- `shortsHideEpochDatesAndUnknownDurationsWithoutDetailRequests`
- `channelNavigationSwitchingAndIndependentPagination`
- `channelTabsRetainTheirSortLoadedPagesAndVisiblePositionWithinTheAccount`
- `fullDescriptionUsesLoadedMetadataAndClosesWhenLeavingTheChannel`
- `streamsOnlyChannelsOpenOnStreamsAndRetryPreservesTheSelection`
- `delayedPagesCannotReplaceTheSelectedTabOrAppendToAnotherChannelRoute`
- `delayedMetadataCannotRestoreAChannelAfterLeavingIt`

### ChannelSpoilersSmokeTest

[Source](../../android/app/src/androidTest/java/net/wingress/mobivious/ChannelSpoilersSmokeTest.kt) — Emulator channel settings, masking, reveals, account failures, DeArrow, AI and offline acceptance.

- `videoMenuGroupsActionsAndKeepsDisplaySettingsOnTheChannelPage`
- `guestEditorValidationPersistenceAndThumbnailFirstTap`
- `accountSparseSaveFailureRetryAndResetPreserveOtherRules`
- `committedSpoilerSaveWithLostResponseIsReconciledWithoutRepeatingWrite`
- `delayedDeArrowCyclesAndPlaybackNotificationStayMasked`
- `timedRulesUseCachedUploadAgeAndRetainUnknownMisses`
- `duplicateOccurrencesRevealIndependently`
- `channelThumbnailTakesPrecedenceOverAiWarningAndExplicitRevealShowsOriginal`
- `accountPreferenceReadFailureKeepsSafePlaceholdersAndCanRetry`
- `clipsAndOfflineDownloadsRespectSourceChannelRules`

### ChaptersPresentationTest

[Source](../../android/app/src/androidTest/java/net/wingress/mobivious/ChaptersPresentationTest.kt) — Chapters Presentation declared scenarios; exact cases are enumerated in the test catalog.

- `openingRevealsCurrentChapterAndSeekingKeepsThePanelOpen`
- `restorationKeepsOpenStateAndScrollButNewOccurrencesResetIt`
- `inlineChapterAndScrubFeedbackKeepAccessibleLongRtlTitles`
- `unavailableChaptersHideTheEntryAndLoadingDisablesSeekActions`

### ChaptersRuntimeTest

[Source](../../android/app/src/androidTest/java/net/wingress/mobivious/ChaptersRuntimeTest.kt) — Chapters Runtime declared scenarios; exact cases are enumerated in the test catalog.

- `videoWithoutDescriptionLoadsWithoutInitializingAnInvalidRegex`
- `emptyDescriptionLoadsWithoutChapters`
- `ordinaryDescriptionLoadsWithoutChapters`
- `manualChaptersLoadOnAndroid`
- `richDescriptionsSupplyMissingChaptersWithoutOverridingPlainChapters`
- `unicodeWhitespaceAndTitlesLoadOnAndroid`
- `liveVideoLoadsWithoutChapters`

### ChaptersSmokeTest

[Source](../../android/app/src/androidTest/java/net/wingress/mobivious/ChaptersSmokeTest.kt) — Chapter selection, visible header/footer titles and full-width seeking across fullscreen, drawer state/lifecycle, live and PiP scenarios; exact cases are enumerated in the test catalog.

- `chapterSelectionNeedsNoExtraRequestsAndScrubbingPreservesPlayback`
- `fullWidthTimelineAndCenteredPlaybackStayInPlaceAcrossFullscreen`
- `fullscreenUsesChapterSheetAndBackClosesItBeforeLeavingFullscreen`
- `chapterDrawerSurvivesRecreationAndWatchFullscreenTransitions`
- `commentsAndChaptersReplaceOneAnotherAndWatchBackOnlyClosesTheDrawer`
- `repeatedVideoQueueOccurrencesAndMinimizationDismissChapters`
- `liveDescriptionsNeverExposeChapters`
- `pipDismissesTheDrawerAndReturningDoesNotReopenIt`

### ClipsSmokeTest

[Source](../../android/app/src/androidTest/java/net/wingress/mobivious/ClipsSmokeTest.kt) — Clips Smoke declared scenarios; exact cases are enumerated in the test catalog. Checks missing-preview stream behavior using Companion only.

- `everyClipRowTapOpensTheClipWhileOverflowKeepsItsActions`
- `clipCloseStopsPlaybackWhileBackAndSwipeOnlyMinimize`
- `playerSettingsEndWithRefreshAndKeepClipPlaybackChoices`
- `clipChannelUsesDiskCachedAvatarAndKeepsThinModeAndFailureFallback`
- `libraryAndChannelListsPaginateRestoreAndShowBothThemes`
- `realDashHlsAndMp4UseIndependentBoundsAndNeverWriteSourceProgress`
- `fullVideoContinuesAtTheSameSceneAndKeepsPlaybackChoices`
- `createPreviewFailedPublishDraftAndDeletionCompleteTheFlow`
- `metadataWithoutStreamsDisablesClipPreviewUntilSourceReturns`
- `editorAndClipSurviveRecreationWithoutReplayingAnIncomingLink`
- `notificationsClampToTheClipAndLegacyFailuresNeverOpenFullVideo`
- `missingScopesAndUnavailableStoryboardsRemainActionable`
- `guestSignInReturnsToCreationAndCancelRestoresPlayingIntent`
- `staleReadsAndUnavailableSourcesKeepCurrentPlaybackAndClearPrivateDrafts`
- `clipBoundsSurviveBufferRefreshFullscreenMiniPlayerAndBackground`
- `trimAccessibilityKeyboardRotationAndWideEditorKeepTheDraftUsable`
- `pictureInPictureKeepsTheRelativeTimelineAndScopedActions`

### CloudflareAccessSmokeTest

[Source](../../android/app/src/androidTest/java/net/wingress/mobivious/CloudflareAccessSmokeTest.kt) — Synthetic edge verification, recovery without relaunch, delayed challenges/rotations, combined gates, encrypted persistence, authentication, playback and downloads.

- `edgeOnlyRestoresBrowsingAndEncryptedClearanceSurvivesStoreRecreation`
- `edgeThenBackendTurnstileUsesSeparateDialogsUntilBothPass`
- `lateCookieRotationRestoresBrowsingAndImagesWithoutRelaunching`
- `aDelayedEdgeChallengeCannotUndoCompletedVerification`
- `lateRotationOpensTheSeparateBackendDialog`
- `cancelledCloudflareStaysDismissedWhenRotationRevealsBackendVerification`
- `rejectedNativeClearanceStaysOpenUntilExplicitRetry`
- `aNewBrowserCookieRecoversAfterARejectedCandidateWithoutReloadingTheDialog`
- `challengedInitialAccountSettingsRestoreHistoryAndPopularWithoutReopening`
- `challengedInitialAccountSettingsPreserveIntentionalSpoilerRules`
- `backendVerificationAlsoRestoresInitialAccountSettings`
- `failedAccountSettingsRecoveryOffersRetryOnTheAffectedHistory`
- `cancellationSurvivesRecreationAndServerChangeDiscardsThePrompt`
- `edgeVerificationIsAvailableOnNativeSignInAndDoesNotReplayLogin`
- `choosingRequiredSignInDoesNotSuppressALaterCloudflareChallenge`
- `clearanceRestoresAfterProcessRestart`
- `registrationBootstrapCanVerifyAndThenRefreshWithoutReplayingSignup`
- `playbackRecoveryKeepsPausedIntentAndManagedDownloadsUseClearance`

### CommentsPresentationTest

[Source](../../android/app/src/androidTest/java/net/wingress/mobivious/CommentsPresentationTest.kt) — Comments Presentation declared scenarios; exact cases are enumerated in the test catalog.

- `lightThemeRichContentAndMetadataAreDistinct`
- `darkThemeLargeFontsAndNarrowLayoutKeepMetadataReadable`
- `wideLayoutRetainsRichTextAndReadOnlyLikeSemantics`

### CommentsSmokeTest

[Source](../../android/app/src/androidTest/java/net/wingress/mobivious/CommentsSmokeTest.kt) — Comments Smoke declared scenarios; exact cases are enumerated in the test catalog.

- `entryHidesSpoilersAndFetchesOnlyWhenOpenedAndReusesLoadedComments`
- `replyPagesAreSeparateAndBackRestoresTheMainScrollPosition`
- `paginationRetryKeepsRowsCursorAndTotalAndSortingResetsTheList`
- `initialRetryEmptyStateAndDisabledPreferenceAreExplicit`
- `delayedSortAndReplyResponsesCannotReplaceAnotherVideo`
- `richTimestampLinksSeekWithoutRestartingAndLongTextExpands`

### CommunityPresentationTest

[Source](../../android/app/src/androidTest/java/net/wingress/mobivious/CommunityPresentationTest.kt) — Community Presentation declared scenarios; exact cases are enumerated in the test catalog.

- `showsAndExportChoicesRemainReachableAtNarrowLargeFontSizes`
- `postActionsSeparateLikesAndShareAboveAFullWidthCommentsButton`
- `invalidPostIdentifiersDisableOnlyTheUnavailableActions`
- `postExpansionRestoresAndKeepsRichLinksInsideTheCard`
- `shortAndStandalonePostBodiesHaveNoExpansionControl`
- `postShareChooserContainsThePostUrlAndChannelOwner`
- `channelIdentityAndRichDescriptionLinksWorkAtNarrowLargeFontSizes`
- `galleryRemainsBrowsableWhenImagesFailAndViewerHasAnAccessibleCloseButton`
- `postCommentPanelKeepsCloseSortingAndReadOnlyMetadataAccessible`

### CommunitySmokeTest

[Source](../../android/app/src/androidTest/java/net/wingress/mobivious/CommunitySmokeTest.kt) — Community Smoke declared scenarios; exact cases are enumerated in the test catalog.

- `specializedTabsSortAndRestoreAfterSearchAndChildNavigation`
- `showsRetryTheirCursorAndIncomingLinksRestoreTheAdvertisedTab`
- `postsPaginationRetainsRowsAndRetriesTheSameCursor`
- `postMediaPollsQuizzesAndUnknownAttachmentsRemainReadable`
- `postCommentsSheetSortsRepliesRetriesAndIgnoresVideoCommentVisibility`
- `feedCommentsSwitchTargetsRejectStaleCardsAndResetWhenLeavingPosts`
- `longFeedPostsExpandInlineAcrossScrollingRecreationAndComments`
- `feedShareLaunchesTheAndroidChooserWithoutOpeningPostDetails`
- `feedCommentsPreserveVideoStateAndRejectLateAccountAndInstanceResponses`
- `delayedPostsAndCommentsCannotOverwriteAnotherRouteOrInstance`
- `sharedPostIntentRecreationAndPlaybackKeepTheirIndependentState`
- `recreationAfterLeavingSharedPostDoesNotReplayItsLaunchIntent`

### ContentLinksSmokeTest

[Source](../../android/app/src/androidTest/java/net/wingress/mobivious/ContentLinksSmokeTest.kt) — Content Links Smoke declared scenarios; exact cases are enumerated in the test catalog.

- `youtubeViewIntentsOpenColdAndWarmWithPreciseTimestampsAndDoNotReplayOnRecreation`
- `sharedChannelAliasesResolveAndRetryWithoutSearching`
- `sharedHashtagsUseNativePaginationAndChannelLinksPreservePlayback`
- `richWatchInformationAndTimestampSeekKeepTheQueueOccurrence`
- `boundsPauseWithoutAdvancingAndReplayStartsAtTheRequestedTime`
- `boundedLoopAndBackgroundModeKeepBoundsInTheService`
- `recreationRetainsOverridesAndSuccessorsKeepOnlyCarriedOptions`
- `sourceOnlyLinksApplyOptionsAndBoundsToTheFirstOccurrence`

### DeArrowSmokeTest

[Source](../../android/app/src/androidTest/java/net/wingress/mobivious/DeArrowSmokeTest.kt) — De Arrow Smoke declared scenarios; exact cases are enumerated in the test catalog.

- `guestSettingsAndOriginalTitleControls`
- `sharedTitlesAcrossListsAndMetadataPreservePlayback`
- `contributionsGuidelinesFailuresAndPrivateIdentity`

### DeviceProfileStorageTest

[Source](../../android/app/src/androidTest/java/net/wingress/mobivious/DeviceProfileStorageTest.kt) — Actual device profile persistence, identity transfers, stale writes, journal restoration and purge coverage. Checks observable playback mode on committed writes and profile changes.

- `playbackJournalMigratesWithIdentitySurvivesRestartAndPurgesWithItsOwner`
- `legacyCommentSourcesRestoreWithoutCrossingGuestAccountOrInstanceBoundaries`
- `guestTwoAccountsAndRestartRestoreOnlyTheirOwnDeviceSaves`
- `capturedWritesRejectSwitchesAndTokenReplacement`
- `trendingCategoryPersistsByAccountAndInstanceAndRejectsStaleWrites`
- `observedPlaybackModeFollowsCurrentProfileAndCommittedWrites`
- `stableRenamesAndUsernameReuseRemainSeparate`
- `legacyRenameAndConfirmedSessionUpgradeTransferOnlyTheirOwnProfile`
- `switchingInstancesAndBackDoesNotDeleteGuestSaves`
- `expiryRetainsAccountDeviceSavesWithoutExposingThemToGuest`
- `deletionPurgesOnlySelectedAccountAndGuestOverridesPersist`
- `legacyMigrationKeepsUnownedValuesGuestAndExpiredPositionsPrivate`
- `malformedEncryptedSessionLeavesUnknownLegacyProgressPrivate`

### DeviceProfilesSmokeTest

[Source](../../android/app/src/androidTest/java/net/wingress/mobivious/DeviceProfilesSmokeTest.kt) — Device Profiles Smoke declared scenarios; exact cases are enumerated in the test catalog.

- `guestAccountTransitionsRestoreSettingsAndNeverRewriteGuestSpeed`
- `existingSessionDiscoversStableIdentityAndLateGuestSavesAreRejected`
- `guestCanBlockFromVideoMenuAndManageItWithoutSigningIn`
- `guestCanCreateAndResetChannelSponsorBlockOverrides`

### DiscoverySearchSmokeTest

[Source](../../android/app/src/androidTest/java/net/wingress/mobivious/DiscoverySearchSmokeTest.kt) — Discovery Search Smoke declared scenarios; exact cases are enumerated in the test catalog.

- `trendingControlsSaveGuestRegionCategoryAndRestoreAcrossTabsAndRecreation`
- `settingsCountryPickerSavesAutomaticallyAndRetainsConfirmedRegion`
- `failedAccountRegionSaveRetainsPreviousSelectionAndCanRetry`
- `mixedSearchPreservesOrderChannelBackScrollRecreationAndRetry`
- `completeFilterControlsChipsRestorationAndNewSearchReset`
- `obsoleteFeatureResponseCannotReplaceNewTypeAndPaginationRetainsFeatures`
- `searchTypesUseCorrectFiltersAndKeepVideoChoices`
- `hiddenMixedPageStillLoadsChannelsAndVisibilityOverrideIncludesBlockedResults`
- `unsupportedOnlyAndRepeatedPagesHaveCorrectEndBehavior`
- `delayedRequestsCannotReplaceNewSearchModeCategoryOrNavigation`
- `controlsAndMixedCardsRemainReachableOnCompactDisplays`

### DownloadSyncSmokeTest

[Source](../../android/app/src/androidTest/java/net/wingress/mobivious/DownloadSyncSmokeTest.kt) — Downloaded history/progress, server/local resume, recreation/recovery, live settings and authentication/account isolation journeys.

- `onlineDownloadSharesHistoryProgressAndCompletion`
- `serverResumeLoadsAndRetryKeepsTheCurrentPosition`
- `downloadedMusicStartsOverForGuestsAndAccountsAndKeepsWatchHistory`
- `failedSyncPersistsAcrossRecreationAndReconnectDrainsWithoutReopeningVideo`
- `preferencesDisableAccountWritesButKeepLocalDownloadResume`
- `settingChangesDuringPlaybackImmediatelyStopAndRestartPositionSync`
- `resumeAuthenticationFailureFallsBackToLocalWithoutRevokingPlayback`
- `authenticationFailureKeepsLocalPlaybackAndOtherAccountsCannotDrainTheQueue`

### DownloadsPersistenceSmokeTest

[Source](../../android/app/src/androidTest/java/net/wingress/mobivious/DownloadsPersistenceSmokeTest.kt) — Downloads Persistence Smoke declared scenarios; exact cases are enumerated in the test catalog.

- `seedBackgroundTransfers`
- `restoreTransfersAndOfflineResume`

### DownloadsSmokeTest

[Source](../../android/app/src/androidTest/java/net/wingress/mobivious/DownloadsSmokeTest.kt) — Downloads Smoke declared scenarios; exact cases are enumerated in the test catalog.

Explicit Ignore: "Emulator 37.2.12 host gfxstream TextureResize SIGSEGV during accepted video conversion. Run on a physical device or fixed emulator."

- `savedDownloadDetailsUseALocalOpaqueSheetAndKeepTheEntry`
- `artworkTitleStatusAndPaddingOpenTheSameOfflineDownload`
- `incompleteEntriesKeepActionsAvailableWithoutStartingPlayback`
- `downloadsOverAnHourUseAnHourTimestamp`
- `dialogRequiresMediaPreservesSelectionAndCreatesDuplicates`
- `allModesAndCaptionsDecodeOfflineWithoutMediaOrMetadataRequests`
- `offlinePlaybackUsesWatchMiniFullscreenPipAndBackgroundControls`
- `failuresRetryWithoutRepeatingCompletedTracksAndDeleteIsIndependent`
- `transfersSurviveRecreationCancellationAndProfileChanges`
- `missingNativeDownloadTracksDisableConfirmation`
- `restrictedDownloadsAndStaleDialogAreRejected`
- `singleVideoAudioAndCaptionExportsUsePickerAndPreserveFiles`
- `combinedExportHasBothTracksAndDecliningConversionStartsNoExport`
- `acceptedVideoConversionPreservesResolutionFrameRateAndBothTracks`

### FeedRefreshJourneyTest

[Source](../../android/app/src/androidTest/java/net/wingress/mobivious/FeedRefreshJourneyTest.kt) — Root toolbar actions and retained first-page refresh across failure, empty results, navigation, Trending filters and subscription pagination/search.

- `rootToolbarsKeepSearchAndYouOwnsSettings`
- `refreshRetainsRowsReplacesPageOneAndRecoversFromFailureAndEmptyResults`
- `navigatingAwayCancelsRefreshAndLateResponsesCannotReplaceTheOtherFeed`
- `refreshKeepsTrendingFiltersAndSubscriptionSearchAndSeparatesPagination`

### FeedRefreshPresentationTest

[Source](../../android/app/src/androidTest/java/net/wingress/mobivious/FeedRefreshPresentationTest.kt) — Pull indicator progress, threshold/cancellation gestures, scrolling, loading guards and accessible refresh actions.

- `partialPullShowsProgressAndReleasingBelowThresholdCancels`
- `thresholdPullRefreshesOnceAndStopsWhenTheRequestFinishes`
- `scrollingTowardTheTopDoesNotRefreshUntilThereIsATopPull`
- `accessibilityRefreshSharesTheLoadingGuardAndDisabledFeedsHaveNoAction`

### HomeSubscriptionsSmokeTest

[Source](../../android/app/src/androidTest/java/net/wingress/mobivious/HomeSubscriptionsSmokeTest.kt) — Home Subscriptions Smoke declared scenarios; exact cases are enumerated in the test catalog.

- `homeHighlightChangesDuringRequestsAndSurvivesNavigationAndRecreation`
- `directoryIsAccessibleAfterFeedScrollAndRestoresSearchAndChannelPositionOnBack`
- `directoryKeepsChannelsOnRefreshFailureRetriesAndReflectsUnsubscribe`
- `directoryGuestPromptAndLateReadsCannotExposeFormerAccountChannels`
- `guestWatchActionsHavePrimaryControlsAndMoreWithoutImplicitQueue`

### InstanceAccessSmokeTest

[Source](../../android/app/src/androidTest/java/net/wingress/mobivious/InstanceAccessSmokeTest.kt) — Fixture-backed verification, browse sign-in and retry, cancellation and context isolation, encryption, playback and protected-download recovery journeys.

- `verificationUsesTheNativePageAndEncryptedInstancePass`
- `automaticVerificationCoalescesDenialsAndRetriesBrowsingOnce`
- `verificationWaitsForTheCurrentBrowseRequestBeforeRetrying`
- `automaticVerificationRetriesTheFailedSearchPageWithoutLosingEarlierResults`
- `requiredLoginUsesNativeSignInWithRegistrationDisabledAndThenVerification`
- `browseLoginCardOpensNativeSignInAndReloadsPopular`
- `cancelledAndRecreatedVerificationCanBeRetried`
- `accountAndServerChangesDiscardVerificationAndRejectStaleCompletions`
- `verificationCompletingInBackgroundKeepsPlaybackPausedWhenBackgroundIsDisabled`
- `unavailableVerificationAndPolicyChangesRemainRetryableWithoutSigningOut`
- `playbackVerificationAutomaticallyRetriesAndKeepsPositionAndOptions`
- `initialMetadataVerificationRetriesOnceAndPreservesAutoplayIntent`
- `closingOrReplacingBlockedPlaybackDiscardsItsPendingRecovery`
- `visibleImagesAndBannersRecoverWhileAnOldDenialArrivesAfterVerification`
- `protectedDownloadsRetryWithoutRepeatingCompleteAssetsAndPlayOffline`
- `requiredSignInDuringPlaybackRetainsThePausedPlayerUntilExplicitRetry`
- `protectedTransferOwnershipChangesStopWorkAndCancellationStaysRetryable`
- `backgroundAndPipAccessExpiryResumeAfterForegroundVerification`
- `cancelledVerificationStaysDismissedAcrossBackgroundAndPipUntilExplicitRetry`
- `rendererFailureOffersAFreshPageWithoutCrashingTheApp`
- `subframeCompletionsAreIgnoredAndRetryReplacesTheVisiblePage`

### LibraryJourneyTest

[Source](../../android/app/src/androidTest/java/net/wingress/mobivious/LibraryJourneyTest.kt) — Library dashboard, playlist, history and downloads journeys across appearance and text sizes. Exact cases appear in the test catalog.

- `libraryPagesAndEditorsKeepPlaybackAndTheirOpaqueControls`
- `downloadProgressFailuresDetailsAndOfflinePlaybackRemainActionable`

### LibraryPresentationTest

[Source](../../android/app/src/androidTest/java/net/wingress/mobivious/LibraryPresentationTest.kt) — Continuous library rows, explicit editor actions, accessibility and responsive toolbars. Exact cases appear in the test catalog.

- `narrowLargeTextDashboardKeepsEveryDestinationReachableInBothAppearances`
- `wideDashboardKeepsLibraryRowsInOrderAndGuestDownloadsAvailable`
- `opaqueToolbarLeavesFirstAndLastRowsAccessibleAtLargeText`
- `playlistFormKeepsSaveAvailableAndPreservesPrivacyAndTrimmedTitle`

### LiveChatSmokeTest

[Source](../../android/app/src/androidTest/java/net/wingress/mobivious/LiveChatSmokeTest.kt) — Live Chat Smoke declared scenarios; exact cases are enumerated in the test catalog.

- `replayOpensOnDemandAndNeverShowsFutureMessagesOrChangesPausedPlayback`
- `failedReplayRetriesItsOffsetWhilePlaybackRemainsUsable`
- `unavailableReplayAndUnsupportedVideoDoNotBreakPlayback`
- `fullscreenDocksBesideAndBackClosesChatBeforeLeavingFullscreen`
- `settingsAutomaticallySaveTextAndAppearanceWithoutASaveFooter`
- `tenPercentDockWrapsLongUnicodeMessagesAndKeepsMenuActionsReachable`
- `overlayDraftSurvivesRotationAndRecreationAndBackCancelsWithoutClosingChat`
- `overlayDragAndResizeSaveCancelWithoutSeekingOrMinimizing`
- `filtersAndTimingSaveForGuestsAndSurviveRecreation`
- `signedInFiltersAndTimingUseDedicatedApisAndSaveFailuresRetry`
- `invalidRegexIsRejectedAndOldScopesExplainHowToRestoreSync`
- `editingTimingWhileItsAccountReadIsDelayedKeepsTheNewValue`
- `chaptersAndCommentsReplaceChatAndTheSameVideoNewOccurrenceStartsClosed`
- `overlayAndDockSupportLargeFontsBothThemesAndAccessibleCloseTargets`
- `miniplayerSuspendsReplayAndRestorationRetainsTheOpenedPanel`
- `portraitFullscreenDocksBelowAndKeepsTheDecodedVideoAspect`
- `guestAndAccountSettingsStayIsolatedAndAppearanceStaysLocal`
- `pipAndBackgroundSuspendRequestsAndRestoreAtTheCurrentPosition`
- `invalidFilterTextDoesNotBlockAnIndependentTimestampChoice`
- `staleChatCallbacksCannotWriteIntoAnotherVideoOrAccount`

### LiveInstanceAccessSmokeTest

[Source](../../android/app/src/androidTest/java/net/wingress/mobivious/LiveInstanceAccessSmokeTest.kt) — Opt-in real-provider backend verification and interactive Cloudflare native browsing/playback acceptance without policy changes.

- `signedInPopularAndHistoryLoadWithConfirmedSettings`
- `realCloudflareClearanceRestoresNativeBrowsingAndPlayback`
- `realProviderCompletesWithoutAccountOrPolicyChanges`

### MediaListPresentationTest

[Source](../../android/app/src/androidTest/java/net/wingress/mobivious/MediaListPresentationTest.kt) — Shared media artwork dimensions, phone/tablet density, RTL, narrow/large-text stacking and hidden-thumbnail layout checks.

- `phoneAndTabletRowsUseLargerArtworkInBothDensitiesAndDirections`
- `narrowAndLargeTextRowsStackAndThinRowsReturnTheArtworkSpace`

### MetadataPresentationTest

[Source](../../android/app/src/androidTest/java/net/wingress/mobivious/MetadataPresentationTest.kt) — Metadata Presentation declared scenarios; exact cases are enumerated in the test catalog.

- `sourceCountsAndWatchingLabelsWrapInBothThemesAndDirections`
- `compactChannelAndVerifiedWatchDetailsRemainReadableAtLargeFont`
- `roundedAndLegacyCountsNeverGainExactTotalsAndEpochDatesStayHidden`

### NavigationHubSmokeTest

[Source](../../android/app/src/androidTest/java/net/wingress/mobivious/NavigationHubSmokeTest.kt) — Navigation Hub Smoke declared scenarios; exact cases are enumerated in the test catalog.

- `feedsKeepIndependentScrollAndSettingsSearchAndChannelReturnToTheirOrigin`
- `libraryHubOwnsHistoryClipsAndPlaylistsAndAccountManagementLivesInSettings`
- `guestLibraryDestinationsReturnFromAuthenticationAndKeepDownloadsPublic`
- `guestAuthenticationBackReturnsToYouOrTheSettingsAccountPage`
- `feedPreferencesAndAccountInstanceChangesInvalidateSavedTabs`
- `settingsAndTabSwitchesKeepServicePlaybackActive`
- `regionChangesDuringSearchOrChildNavigationReloadTheReturningFeed`
- `playlistSegmentsKeepTheirOwnPositionsAcrossDetailsAndGlobalSearch`
- `libraryAndFeedPresentationAdaptToThemesLargeTextNarrowAndLandscapeScreens`

### OpaqueSurfacesPresentationTest

[Source](../../android/app/src/androidTest/java/net/wingress/mobivious/OpaqueSurfacesPresentationTest.kt) — Opaque controls and panels remain independent of scrolling artwork and backgrounds. Exact cases appear in the test catalog.

- `ordinarySurfacesRemainOpaqueOverChangingScenery`

### OpeningLinksPresentationTest

[Source](../../android/app/src/androidTest/java/net/wingress/mobivious/OpeningLinksPresentationTest.kt) — Installed manifest matching for all eight YouTube hosts and excluded URLs, setup guidance and package-specific settings shortcut/fallback.

- `manifestMatchesAllEightHostsOverHttpAndHttps`
- `manifestExcludesUnrelatedPagesHostsAndSchemes`
- `settingsScreenExplainsSelectionAndOffersTheSystemShortcut`
- `shortcutTargetsTheInstalledPackageAndFallsBackToAppDetails`

### OriginalTitlesSmokeTest

[Source](../../android/app/src/androidTest/java/net/wingress/mobivious/OriginalTitlesSmokeTest.kt) — Original-title guest/account persistence, failed-save Retry/Revert, recreation, refresh/pagination, playback continuity, DeArrow, spoilers and unavailable-original fallback.

- `guestTogglePersistsAndReopenedFeedUsesSelectedTitle`
- `accountChoiceSyncsAndFailedSaveCanRevertAndRetry`
- `activePlaybackKeepsTitleUntilRefreshAndPreservesPositionAndSpeed`
- `loadingMoreAfterAChoiceChangeRestartsSearchAtPageOne`
- `dearrowAndSpoilersUseSelectedTitleAndUnavailableOriginalFallsBack`

### PanelPresentationTest

[Source](../../android/app/src/androidTest/java/net/wingress/mobivious/PanelPresentationTest.kt) — Drawer header, modal scrolling and busy library-action layout and behavior scenarios.

- `narrowLargeTextHeaderKeepsNavigationActionsAndRowsReachable`
- `modalSheetKeepsHeaderPinnedAndLastOptionReachable`
- `libraryPanelKeepsBusyDismissalAndActionSemantics`

### PlaybackQueuePresentationTest

[Source](../../android/app/src/androidTest/java/net/wingress/mobivious/PlaybackQueuePresentationTest.kt) — Playback Queue Presentation declared scenarios; exact cases are enumerated in the test catalog.

- `implicitPlaybackNeverShowsAQueueRegardlessOfItemCount`
- `followingDuplicateOccurrencesOnlyScrollsTheBoundedInnerList`
- `collapsedQueueStaysCollapsedOnAdvanceAndReopensAtCurrentOccurrence`
- `loadingAndRecoveryRemainVisibleWithoutDetailsAndWhileCollapsed`
- `narrowDarkLargeFontLayoutKeepsActionsAccessible`
- `light390dpLayoutKeepsActionsAccessible`

### PlaybackStatisticsPresentationTest

[Source](../../android/app/src/androidTest/java/net/wingress/mobivious/PlaybackStatisticsPresentationTest.kt) — Statistics scrolling/pinned actions, large text, light/dark RTL layout and selectable clipboard failure/retry checks.

- `detailsRemainScrollableWithPinnedActionsLargeTextRtlAndBothThemes`
- `failedClipboardRetainsSelectableSnapshotAndRetryCopiesThatSnapshot`

### PlaybackStatisticsSmokeTest

[Source](../../android/app/src/androidTest/java/net/wingress/mobivious/PlaybackStatisticsSmokeTest.kt) — Real decoder/copy/More journeys, source refresh/queue changes, lifecycle suspension, recreation/fullscreen and streaming/offline modes.

- `moreEntryShowsRealDecoderDataAndCopiesFreshSanitizedDiagnosticsWithoutRequests`
- `fullscreenRecreationBackAndPanelGesturesPreservePlayback`
- `hiddenBackgroundAndPipSuspendObservationAndResumeTheSameOverlay`
- `miniPlayerAndSettingsSuspendStatisticsAndRestoreTheSessionToggle`
- `refreshQueueAdvanceHlsProgressiveAndAudioOnlyResetSourceMeasurements`
- `downloadedPlaybackMarksNetworkMetricsUnavailable`
- `liveWindowReportsAvailableEdgeDistance`

### PlaybackVisibilitySmokeTest

[Source](../../android/app/src/androidTest/java/net/wingress/mobivious/PlaybackVisibilitySmokeTest.kt) — Playback Visibility Smoke declared scenarios; exact cases are enumerated in the test catalog.

- `darkeningFollowsPictureAcrossRefreshAndClearsOnNewOccurrence`
- `pinchPanRestoreAndResetOnClose`
- `swipesMinimizeAndRestoreTheSameLiveSurfaceAndPreservePausedPlayback`
- `portraitBrowsingResizeKeepsTheLiveSurfaceSessionAndSelections`
- `incompleteAndCanceledDragsReturnAndBothSidewaysDirectionsStopPlayback`
- `claimedPresentationDragCancelsAccumulatedSeekAndRestoresPlayingIntent`
- `fullscreenSwipeReturnsToWatchBeforeMinimizingAndButtonsAndSemanticsMatch`
- `fullscreenTopEdgeSwipesLeavePlaybackFullscreenInBothOrientations`
- `timelineCommentsQueueAndMiniButtonsKeepPriorityOverPresentationGestures`
- `miniStateSurvivesActivityRecreationAndSystemAnimationScaleZero`
- `miniPlayerShowsMovingFramesAndPreservesPlaybackAndAudioMode`
- `fullScreenPipHiddenPlaybackAndSettingsHaveCorrectWakeOwnership`
- `miniPlayerAdvancesQueueAndCompletionReleasesWake`
- `visibleVideoOutlastsSystemScreenTimeout`
- `narrowLayoutsKeepActionsAndMiniPlayerAccessibleWithLargeTitles`

### PlayerControlsPresentationTest

[Source](../../android/app/src/androidTest/java/net/wingress/mobivious/PlayerControlsPresentationTest.kt) — Portrait centering, readable chapter text and two-row/full-width seeking layouts, tiny-popup transitions, large text/RTL, fullscreen/landscape compatibility, playback states and 25% dim rendering.

- `portraitTransportStaysCenteredAcrossPhoneSizesLargeTextRtlAndTinyPictures`
- `portraitControlsRecoverFromTinyPopupAndHideTogether`
- `tinyPopupDispatchesChapterSettingsChatAndFullscreenActions`
- `landscapeRetainsItsCompactHeaderTransportFallback`
- `noSeekButtonsAndChatStaysToTheLeftOfSettings`
- `oneTwentyFivePercentDimCoversThePictureWithoutLocalControlBackings`
- `multiHourTimestampCompactsAtLargeFontsWithoutLosingChapterOrSeeking`
- `loadingAndRetryRemainInsideTheRailInShallowVideo`
- `chapterTracksScrubbingAndSupportsClickAndKeyboardWithoutDisplacingSettings`
- `playbackKeepsPlayPauseReplayDisabledAndLoadingStates`
- `delayedLiveRetainsItsActionInCompactPortraitAndFullscreen`
- `videosWithoutChaptersKeepTimeAndIconsAndLiveDurationLabel`

### PlayerFeedbackPresentationTest

[Source](../../android/app/src/androidTest/java/net/wingress/mobivious/PlayerFeedbackPresentationTest.kt) — SponsorBlock clearance against individual controls across compact/regular, RTL and large-text layouts, popup access, seek feedback, actions and shared 25% dim rendering.

- `compactActionsStayAtBottomLeftAndClearTheTimelineAndOtherControls`
- `skipAndCloseRemainAccessibleAndConfirmationIsCompact`
- `seekAndSponsorActionsUseTheSharedDimWithoutLocalBackings`

### PlaylistRssSmokeTest

[Source](../../android/app/src/androidTest/java/net/wingress/mobivious/PlaylistRssSmokeTest.kt) — Playlist Rss Smoke declared scenarios; exact cases are enumerated in the test catalog.

- `allSubscriptionExportsOpenSaveAndShareTheSelectedBodyAndMimeType`
- `subscriptionExportRetryLegacyServersAndLateFormatsNeverReplaceTheCurrentSelection`
- `pendingSubscriptionAtSignInKeepsOwnedAndSubscribedPlaylists`
- `libraryGroupsAndReadOnlySubscriptionsFollowOwnerUpdates`
- `nestedPlaylistSubscriptionDoesNotOpenThePlaylist`
- `ownedPlaylistDeletionStillRequiresConfirmation`
- `signInRetainsSubscriptionIntentAndFailureCanRetry`
- `typedDiscoveryAndChannelPaginationKeepMixSeeds`
- `rssSheetsOfferCorrectLinksFilesAndClearOnAccountChange`

### ProtectedDownloadsPersistenceSmokeTest

[Source](../../android/app/src/androidTest/java/net/wingress/mobivious/ProtectedDownloadsPersistenceSmokeTest.kt) — Two-phase protected download process-death, encrypted pass and offline playback acceptance.

- `seedProtectedTransfers`
- `restoreProtectedTransfersRequireRetryAndRetainOfflinePlayback`

### QueueLibrarySmokeTest

[Source](../../android/app/src/androidTest/java/net/wingress/mobivious/QueueLibrarySmokeTest.kt) — Queue and library journeys, including retained playlist scroll after direct and service-owned deletion.

- `standaloneManualQueueCollapseAndNewSessionVisibility`
- `singleItemQueueWithoutRecommendationsAndImplicitContinuation`
- `invalidQueueDurationsKeepTheServiceTimelineAndPlaybackUsable`
- `playlistLaunchLinkDoesNotRestartTheQueueOnRecreation`
- `guestSaveSignInCreateAndRetryKeepsCreatedPlaylist`
- `audioMenuStartsWithoutVideoAndCarriesThroughNext`
- `duplicateOccurrencesAutomaticAdvanceAndRepeatAll`
- `localRemovalDoesNotDeleteSavedPlaylistAndCurrentFinishes`
- `playlistDeletionKeepsScrollAndPagesForDirectAndQueueRemovals`
- `backgroundQueueAndActivityRecreationUseServiceState`
- `mixAndPlaylistLinksRetainContextsAndMixDisablesAll`
- `repeatOneRestartsAndRemovedPlayingSourceStillAdvances`
- `pictureInPictureKeepsServiceOwnedAdvancement`
- `blockUndoAndAccountChangeInvalidateOldUndoAndQueue`

### ResponsiveShellSmokeTest

[Source](../../android/app/src/androidTest/java/net/wingress/mobivious/ResponsiveShellSmokeTest.kt) — Real emulator window widths 320/360/448/600/840/1200dp and font scales 1/1.3/2 in both appearances; visible root labels, non-overlapping targets and bar/rail layout. Exact methods appear in the test catalog.

- `fourRootsKeepLabelsTargetsAndReadingBoundsAcrossWindowAndFontMatrix`
- `keyboardTabAndEnterNavigateAndSubmitSearchExactlyOnce`
- `authenticationFieldsAndSubmitRemainReachableAtNarrowLargeTextAndWideSizes`

### SabrFixture

[Source](../../android/app/src/androidTest/java/net/wingress/mobivious/SabrFixture.kt) — Loopback UMP and live DASH fixtures, generated media, alternate audio, captions, renewal, access and playback-state recovery. Includes native playback, unavailable proxy and access response fixtures with request order.

Test support/helper file; no declared `@Test` methods.

### SabrPlaybackSmokeTest

[Source](../../android/app/src/androidTest/java/net/wingress/mobivious/SabrPlaybackSmokeTest.kt) — Live and fixture playback, A/V synchronization, renewal, track and caption switching, independent clip preview, live window, history, SponsorBlock, PiP and notification controls. Verifies playback mode order and request counts, terminal access failures, fallback, and mode switching in preview.

- `synchronizedPlaybackSeeksAndAdvancesAcrossBackground`
- `adaptiveManualCodecsStableVolumeAndListen`
- `alternateAudioSurvivesLongPlaybackAndExpiry`
- `loopbackAlternateAudioAcrossExtendedRenewal`
- `liveManifestRetainsMovingWindow`
- `loopbackLiveDashRefreshAndDefaultSeek`
- `captionCuesSurviveRenewalAndSeek`
- `selectedCaptionAndDubSurviveExpiryDuringSeek`
- `independentPreviewAndBoundedServiceClip`
- `loopbackIndependentPreviewAndBoundedServiceClip`
- `playbackModesRespectOrderAndAccess`
- `preferSabrPreviewIgnoresStandardWhenAvailable`
- `unavailableAndUnsupportedStreamsRecoverOnExplicitRetry`
- `sponsorSkipHistoryResumeAndPipShareServicePlayback`
- `expiredSessionRenewsOnceAndRetainsPause`
- `verificationWhilePausedRestoresTheSameOccurrence`
- `transientSegmentFailureUsesServiceBudgetWithoutRediscovery`
- `replacementAndInstanceChangeCancelBlockedLoads`

### SearchExperienceSmokeTest

[Source](../../android/app/src/androidTest/java/net/wingress/mobivious/SearchExperienceSmokeTest.kt) — Search editor, history, suggestions, filters, profile isolation and mixed-result presentation acceptance.

- `freshSearchEditCancelRecreationAndFiltersPreserveTheRightState`
- `recentAndLiveRowsSubmitOnceAndSupportEditingRemovingAndClearing`
- `suggestionFailuresAndDelayedResponsesNeverBlockOrReplaceTheCurrentQuery`
- `historyAndOptionsAreLocalToTheActiveProfileAndSurviveRecreation`
- `filtersResetAndRemovalKeepTheQueryAndVisibilityPreference`
- `mixedCardsRemainDistinctInThemesThinModeNarrowLargeTextAndLandscape`

### SearchHistorySmokeTest

[Source](../../android/app/src/androidTest/java/net/wingress/mobivious/SearchHistorySmokeTest.kt) — Search and history journeys, including deletion on later filtered pages and recovery after failed reads.

- `iconImeAndPhysicalEnterEachSubmitExactlyOnce`
- `imeSubmissionPreservesPastedVideoTimestamps`
- `channelSearchPaginationAndClearRestoreSelectedStreams`
- `emptyScopedSubmissionRestoresTheSelectedChannelTab`
- `channelSearchOpeningBlurAndRecreationKeepSubmissionExplicit`
- `subscriptionSearchLoadsBeyondHiddenPagesAndIgnoresFeedOnlyFilters`
- `historySearchCoversLaterPagesAndDateGroupsKeepUnknownEntries`
- `historyRemovalPreservesProgressAndClearRequiresConfirmation`
- `historyDeletionKeepsLaterSearchResultsThroughFailuresAndRetry`
- `oldHistoryServerRetainsViewingAndExplainsDisabledSearch`
- `delayedSearchCannotReplaceNewChannelTabOrAccount`
- `historyPaginationReloadsWhenServerCalendarDayChanges`

### SecondaryScreensJourneyTest

[Source](../../android/app/src/androidTest/java/net/wingress/mobivious/SecondaryScreensJourneyTest.kt) — Settings, account, community and other secondary-screen interaction coverage. Exact cases appear in the test catalog.

- `modalChannelSettingsKeepInputAndCloseWhenInputMethodOpens`
- `settingsFormsMenusAndAuthenticationStayReachable`
- `everySettingsCategoryUsesOpaqueSurfacesAndKeepsControlsReachable`
- `accountManagementUsesQuietFormsAndExplicitConfirmations`
- `subscriptionMenuPendingFailureAndRetryNeverMisrepresentMembership`
- `guestSubscribeCompletesAfterSignInAndReturnsToTheCreator`
- `canceledSubscribeSignInDoesNotChangeALaterAccount`

### SeekPreviewsSmokeTest

[Source](../../android/app/src/androidTest/java/net/wingress/mobivious/SeekPreviewsSmokeTest.kt) — Storyboard previews, 250 ms request timing, configurable tap batches, accessibility/Media3/PiP seeks, video/clip bounds and lifecycle rendering.

- `draggingShowsFullPlayerHighestResolutionAndRestoresPlayingOrPausedIntent`
- `dragCancellationAndFullscreenTransitionClearPreviewsWithoutCommitting`
- `tapDownloadsUpdateWithin250MillisecondsAndReuseSheetsAcrossBursts`
- `everyIntervalReachesAccessibilityMediaAndPipActionsAtEveryPlaybackSpeed`
- `tapBatchCapturesItsIntervalAndNextBatchUsesRefreshedSettings`
- `mediaSeekCommandsRespectExplicitVideoEndBounds`
- `pipLabelsAndButtonsUseTheSelectedInterval`
- `clipsUseSourceOffsetsButKeepRelativeTimelineLabelsAndBounds`
- `unavailableAndInvalidCropsLeaveSeekingUsableAndNeverShowTheSpriteSheet`
- `hiddenThumbnailsAndAudioOnlyPlaybackDoNotRequestPreviews`
- `slowImagesCannotAppearAfterCancellationOrARepeatedVideoOccurrenceChange`
- `minimizationAndPipCancelPreviewsAndRestorePlayingIntent`
- `liveVideoMetadataSuppressesPreviewRequestsEvenWhenTheFixtureTimelineIsSeekable`

### ServiceComposeRule

[Source](../../android/app/src/androidTest/java/net/wingress/mobivious/ServiceComposeRule.kt) — Service-aware Compose/device setup and cleanup support.

Test support/helper file; no declared `@Test` methods.

### SettingsSmokeTest

[Source](../../android/app/src/androidTest/java/net/wingress/mobivious/SettingsSmokeTest.kt) — Automatic per-field saves and invalid/failed edits, playback/codec settings, device appearance persistence, recreation/account isolation and System mode updates. Checks immediate playback mode row and menu updates, recreation and profile persistence.

- `legacyCommentsNormalizeForGuestsAndAccountsAndFailedTogglesRetryAfterRecreation`
- `openingLinksIsReachableAndSurvivesRecreation`
- `seekIntervalPersistsForGuestsAndAccountsAndPreservesFailedSaves`
- `outstandingChatValidationLinksToTheActualControlsAndReverts`
- `deviceAccentSavesImmediatelyAndSurvivesRecreationAndAccountChange`
- `retiredDeviceOptionsStayAbsentInAppearanceAndPlayerSettings`
- `systemAppearanceChangesPreserveAutomaticPreferencePage`
- `fullScreenNavigationAndAutomaticChangesSurviveRecreation`
- `guestPlaybackDefaultsAndLocalResumeReachPlayer`
- `failedAutomaticSaveKeepsRequestedValueAcrossNavigationRecreationAndRetry`
- `codecSettingPrecedesQualityAndSyncsInBothDirections`
- `playbackModePersistsPerProfile`
- `preferredAudioSavesForGuestsAndAccountsAndRetainsFailedEdits`

### SponsorBlockSmokeTest

[Source](../../android/app/src/androidTest/java/net/wingress/mobivious/SponsorBlockSmokeTest.kt) — Sponsor Block Smoke declared scenarios; exact cases are enumerated in the test catalog.

- `guestSheetColorValidationPersistenceAndMarkers`
- `manualDismissAutoOverlapReplayFullscreenAndRefresh`
- `sharedChannelOverridesFailedDraftAndReset`
- `serviceBackgroundAudioPipAndStaleCommands`
- `failureAndLivePlaybackStayUsableWithoutPrompts`

### StreamControlsSmokeTest

[Source](../../android/app/src/androidTest/java/net/wingress/mobivious/StreamControlsSmokeTest.kt) — Stream Controls Smoke declared scenarios; exact cases are enumerated in the test catalog.

- `exactTracksMenusRefreshRetryAndReconnection`
- `savedQualityDefaultsSelectActualSupportedTracks`
- `preferredAudioSelectsTheFirstSegmentIncludingFallbacksRegionsAndAudioOnly`
- `progressiveAudioDisplaysItsActiveTrackWithoutAnExplicitOverride`
- `originalAudioIgnoresAnUpstreamDefaultDubAndManualDubSurvivesRefresh`
- `manualAudioSurvivesRefreshRetryReconnectionAndNextVideoUsesSavedDefaults`
- `codecPreferencesReachTheFirstDashSegmentAndFallbackWithinTheResolution`
- `codecAutoAndManualChoicesSurviveRefreshRetryAndReconnection`
- `nextQueueOccurrenceUsesSavedDefaultsAndMenusRetainAtMostFourPerGroup`
- `consecutiveSingleTapsAccumulateAndOppositeTapResets`
- `accumulationFreezesPlayingVideoAndCompetingActionsCancel`
- `fullscreenAndPipEntryCancelAccumulation`

### SubscriptionJourneyTest

[Source](../../android/app/src/androidTest/java/net/wingress/mobivious/SubscriptionJourneyTest.kt) — Subscription feed/directory, channel and related tool navigation journeys. Exact cases appear in the test catalog.

- `feedDirectoryAndCreatorSheetsRetainPlaybackAndTheirOrigin`
- `darkOpaqueFeedAndExportsRetainAccessibleControls`
- `wideFeedsUseTwoColumnsAndReducedMotionPreservesNavigation`

### SubscriptionPresentationTest

[Source](../../android/app/src/androidTest/java/net/wingress/mobivious/SubscriptionPresentationTest.kt) — Subscription/channel hierarchy, scoped search, native controls and large-text layout. Exact cases appear in the test catalog.

- `feedSearchPlaceholderFitsTheAvailableWidth`
- `narrowLargeTextFeedReflowsAndKeepsItsContentBelowChrome`
- `directoryLastRowAndCountStayAccessibleWithLargeTextAndOpaqueSurfaces`
- `channelTabsScrollAndSortMenusKeepTheirSelectedSemantics`

### SubscriptionSortingSmokeTest

[Source](../../android/app/src/androidTest/java/net/wingress/mobivious/SubscriptionSortingSmokeTest.kt) — Directory sort/filter, relevance-ordered feed shortcuts, refresh/fallback and account isolation journeys.

- `relevanceDefaultAndAllFourSortsFilterLocallyWithCorrectDetails`
- `feedShortcutsUseRelevanceDespiteDirectorySortAndFilter`
- `choiceSurvivesNewActivityAndIsScopedToInstance`
- `legacyAndPermissionFallbackKeepChoiceWhileFailuresRetainRows`
- `repeatWatchesAndMemberPreferenceRefreshStatsAndLateReadCannotSurviveSignOut`

### SubscriptionsPresentationTest

[Source](../../android/app/src/androidTest/java/net/wingress/mobivious/SubscriptionsPresentationTest.kt) — Subscriptions Presentation declared scenarios; exact cases are enumerated in the test catalog.

- `sortingAndDetailsFitNarrowScreensWithLargeTextAndProduceScreenshots`
- `narrowLightAndDarkDirectoriesKeepSearchPinnedAndRowsAccessible`
- `liveNameSearchAndClearWorkInThinModeAndEmptyStatesStayDistinct`

### VideoInformationPresentationTest

[Source](../../android/app/src/androidTest/java/net/wingress/mobivious/VideoInformationPresentationTest.kt) — Video Information Presentation declared scenarios; exact cases are enumerated in the test catalog.

- `watchNoticesShowOnlySuppliedAiDisclosure`
- `metadataAndCreditsFitNarrowDarkLargeFontLayouts`
- `descriptionOwnsMetadataVisibilityAndGenreLinksStillWork`
- `emptyDescriptionsStillShowMetadataAndMissingMetadataAddsNoSection`
- `richDescriptionPreservesFormattingAndNativeLinkTargets`
- `plainFallbackLinksTimestampsAndHashtagsWithoutExecutingHtml`

### ViewCountsSmokeTest

[Source](../../android/app/src/androidTest/java/net/wingress/mobivious/ViewCountsSmokeTest.kt) — Supplied counts across Up next, history, playlist/mix pagination, duplicate/manual queues, recreation, clip sources and offline downloads.

- `upNextAndManualQueueKeepSuppliedCountsWithoutExtraVideoRequests`
- `historyPlaylistAndMixPaginationUseSuppliedCountsWithoutFetchingVideos`
- `duplicatePlaylistQueueCountsSurvivePaginationAndRecreation`
- `clipsIdentifySourceCountsAndDownloadsRetainCountsOffline`

### VisibilitySmokeTest

[Source](../../android/app/src/androidTest/java/net/wingress/mobivious/VisibilitySmokeTest.kt) — Visibility Smoke declared scenarios; exact cases are enumerated in the test catalog.

- `guestBrowsingSettingAndBadgesCoverCompactTextOnlyLayouts`
- `hiddenSearchPagesRemainReachableAndSearchOverrideCanReset`
- `cardBlockSearchOverrideAndChannelHeaderPreserveLibraryAccess`
- `managerRetainsFailedChangesAndRefreshesWebsiteState`
- `directMemberPlaybackChannelBlockingAndRecommendationsKeepPlayerRunning`
- `savedSearchOverridesAndSnapshotsAreOwnedByEachAccountAndInstance`

### VisualFixesSmokeTest

[Source](../../android/app/src/androidTest/java/net/wingress/mobivious/VisualFixesSmokeTest.kt) — Visual Fixes Smoke declared scenarios; exact cases are enumerated in the test catalog.

- `watchViewportStaysFixedAcrossMiniChromeChangesAndCoversTheBottomInset`
- `captchaFocusAndTypedAnswerStayAboveNavigationAndKeyboard`

### VisualSurfaceRegressionTest

[Source](../../android/app/src/androidTest/java/net/wingress/mobivious/VisualSurfaceRegressionTest.kt) — Visual Surface Regression declared scenarios; exact cases are enumerated in the test catalog.

- `artworkAvailabilityPreservesAnOpenControlMenu`
- `roundedActionsLeaveTheContrastingContainerVisibleAtTheirCorners`
- `wrappedToolbarTitleMasksScrollingGlyphsAndReservesMeasuredInsets`
- `launcherSymbolsStayInsideTheSafeRegionForEveryMask`
- `multipartToolbarPlacesControlsBelowTheSafeTitle`

### WatchCommentsPresentationTest

[Source](../../android/app/src/androidTest/java/net/wingress/mobivious/WatchCommentsPresentationTest.kt) — Watch Comments Presentation declared scenarios; exact cases are enumerated in the test catalog.

- `opaquePanelLeavesFirstCommentReadableAndKeepsSortAndRepliesWorking`

### WatchPlayerResizePresentationTest

[Source](../../android/app/src/androidTest/java/net/wingress/mobivious/WatchPlayerResizePresentationTest.kt) — Watch Player Resize Presentation declared scenarios; exact cases are enumerated in the test catalog.

- `playerTracksAnActiveDragAndOnlyExpandsNearTheTop`
- `shortPageStaysCompactAfterItsListStopsScrollingAndFlingCanExpandIt`
- `flingContinuesIntoTheListAfterThePlayerReachesItsHeightLimit`
- `commentsMinimizationAndRecreationKeepProgressButANewOccurrenceResetsIt`
- `smallLandscapePlayerDoesNotConsumeScrollingForAnInvisibleResize`

### WatchPresentationTest

[Source](../../android/app/src/androidTest/java/net/wingress/mobivious/WatchPresentationTest.kt) — Filled watch action circles, one-row geometry, wrapping labels, tooltips, menus, neutral surfaces and disclosure accessibility.

- `expandedWatchUsesFlatNeutralSurfacesInBothThemes`
- `moreMenuSurvivesThemeAndWidthChanges`
- `actionsKeepVisibleLabelsAndDisabledDownloads`
- `circlesStayInOneRowAndLargeLabelsWrapWithoutClippingInRtl`
- `disclosureKeepsExpandedSemanticsAndWrapsWithLargeTextInOpaqueMode`
- `longPressShowsTheActionTooltipWithoutActivatingTheButton`

### WatchedIndicatorsSmokeTest

[Source](../../android/app/src/androidTest/java/net/wingress/mobivious/WatchedIndicatorsSmokeTest.kt) — Watched Indicators Smoke declared scenarios; exact cases are enumerated in the test catalog.

- `sharedCardsCoverListsAndCompactThumbnailFreeLayouts`
- `guestsUseLocalProgressOnlyWhenResumeIsEnabled`
- `unknownDurationAndLiveCardsKeepBadgesWithoutPartialBars`
- `historyRemovalPreservesProgressAndClearRemovesBoth`
- `playbackUpdatesInBackgroundAndCompletionKeepsTheWatchedBadge`
- `refreshFailureRetainsStateAndSignOutHidesAccountIndicators`

Inventory total: **1105 declared test methods** (including ignored tests).
