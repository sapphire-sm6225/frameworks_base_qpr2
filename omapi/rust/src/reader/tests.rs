use super::*;

use std::{
    cell::RefCell,
    rc::Rc,
    sync::{Arc, Mutex, RwLock},
    thread,
};

use android_hardware_secure_element::aidl::android::hardware::secure_element::{
    ISecureElement::{BnSecureElement, ISecureElement, MockISecureElement},
    ISecureElementCallback::ISecureElementCallback,
    LogicalChannelResponse::LogicalChannelResponse,
};
use android_se_omapi::aidl::android::se::omapi::ISecureElementListener::{
    BnSecureElementListener, ISecureElementListener,
};
use binder::{BinderFeatures, ExceptionCode, Result, Strong};

use crate::utils::binder_exception;
use googletest::prelude::*;
use googletest::test as gtest;
use mockall::predicate as mp;
use mockall::*;

fn init() {
    android_logger::init_once(
        android_logger::Config::default()
            .with_tag("se_service_test")
            .with_max_level(log::LevelFilter::Trace)
            .with_log_buffer(android_logger::LogId::System)
            .format(|buf, record| {
                writeln!(
                    buf,
                    "{}:{} - {}",
                    record.file().unwrap_or("unknown"),
                    record.line().unwrap_or(0),
                    record.args()
                )
            }),
    );
}

struct TestListener {}
impl TestListener {
    fn new_binder() -> Strong<dyn ISecureElementListener> {
        BnSecureElementListener::new_binder(TestListener {}, BinderFeatures::default())
    }
}
impl binder::Interface for TestListener {}
impl ISecureElementListener for TestListener {}

fn reader_name(prefix: &str) -> String {
    format!("{prefix}{:?}", thread::current().id())
}

#[gtest]
fn open_session() -> Result<()> {
    init();

    let mut se_mock = MockISecureElement::new();
    se_mock.expect_init().returning(|_| Ok(()));
    se_mock.expect_isCardPresent().returning(|| Ok(true));
    let se = BnSecureElement::new_binder(se_mock, BinderFeatures::default());

    let reader = AidlReader::new_native_binder(&reader_name("ESE0"), se)?;

    let session = reader.openSession()?;
    assert!(!session.isClosed()?);

    session.close()?;
    assert!(session.isClosed()?);

    Ok(())
}

#[gtest]
fn open_session_no_card() -> googletest::Result<()> {
    init();

    let mut seq = Sequence::new();
    let (se, _) = build_mock_se(|mock| {
        mock.expect_isCardPresent().times(1).in_sequence(&mut seq).returning(|| Ok(false));
    });

    let reader = AidlReader::new_native_binder(&reader_name("ESE0"), se)?;

    let err = reader.openSession().unwrap_err();
    assert_that!(err.exception_code(), eq(ExceptionCode::SERVICE_SPECIFIC));
    assert_that!(err.service_specific_error(), eq(1));
    assert_that!(err.get_description(), contains_substring("Secure Element is not present"));

    Ok(())
}

#[gtest]
fn no_atr_until_callback() -> Result<()> {
    init();

    let mut seq = Sequence::new();
    let (se, _) = build_mock_se(|mock| {
        mock.expect_isCardPresent().times(1).returning(|| Ok(true));
    });

    let reader = AidlReader::new_native_binder(&reader_name("ESE0"), se.clone())?;

    let session = reader.openSession()?;
    assert_eq!(session.getAtr()?, None);

    Ok(())
}

#[gtest]
fn get_atr() -> Result<()> {
    init();

    const ATR: &[u8] = "Hello".as_bytes();

    let mut seq = Sequence::new();
    let (se, on_state_change) = build_mock_se(|mock| {
        mock.expect_isCardPresent().times(1).in_sequence(&mut seq).returning(|| Ok(true));
        mock.expect_getAtr().times(1).in_sequence(&mut seq).returning(|| Ok(ATR.to_vec()));
    });

    let reader = AidlReader::new_native_binder(&reader_name("ESE0"), se.clone())?;
    on_state_change(true, "connected");

    let session = reader.openSession()?;
    assert!(!session.isClosed()?);

    assert_eq!(session.getAtr()?, Some(ATR.to_vec()));

    Ok(())
}

#[gtest]
fn no_channel_until_callback() -> Result<()> {
    init();

    let mut seq = Sequence::new();
    let (se, on_state_change) = build_mock_se(|mock| {
        mock.expect_isCardPresent().times(1).in_sequence(&mut seq).returning(|| Ok(true));
        mock.expect_openBasicChannel().times(1).in_sequence(&mut seq).returning(|_, _| Ok(vec![]));
    });
    let death_listener = TestListener::new_binder();

    let reader = AidlReader::new_native_binder(&reader_name("ESE0"), se.clone())?;
    let session = reader.openSession()?;

    // Try to get a channel.  Should fail because SE hasn't called back yet.  Also, shouldn't
    // fulfill the mock expectation of a call to ISecureElement::openBasicChannel().
    let channel = session.openBasicChannel(None, 0x00, &death_listener);

    let err = channel.expect_err("Should be an error");
    assert_eq!(err.exception_code(), ExceptionCode::SERVICE_SPECIFIC);
    assert!(err.get_description().contains("Secure Element is not connected"));

    // Simulate SE callback and availability, now opening the channel will work.
    on_state_change(true, "Hello")?;
    let _channel = session.openBasicChannel(None, 0x00, &death_listener);

    Ok(())
}

#[gtest]
fn open_basic_channel() -> Result<()> {
    init();

    let mut seq = Sequence::new();
    let (se, on_state_change) = build_mock_se(|mock| {
        mock.expect_isCardPresent().times(1).in_sequence(&mut seq).returning(|| Ok(true));
        mock.expect_openBasicChannel().times(1).in_sequence(&mut seq).returning(|_, _| Ok(vec![]));
        mock.expect_transmit()
            .withf(|apdu| apdu == [0x00, 0x00, 0x00, 0x00, 0x00])
            .times(1)
            .in_sequence(&mut seq)
            .returning(|apdu| {
                debug!("{:?}", apdu);
                Ok(vec![0x90, 0x00])
            });
        // Transmit is called to re-select the default applet when closing
        mock.expect_transmit()
            .withf(|apdu| apdu == [0x00, 0xA4, 0x04, 0x00, 0x00])
            .times(1)
            .in_sequence(&mut seq)
            .returning(|_| Ok(vec![0x90, 0x00]));
        // Then the channel is closed.
        mock.expect_closeChannel()
            .with(mp::eq(0))
            .times(1)
            .in_sequence(&mut seq)
            .returning(|_| Ok(()));
    });
    let death_listener = TestListener::new_binder();

    let reader = AidlReader::new_native_binder(&reader_name("ESE0"), se)?;
    on_state_change(true, "Hello")?;

    let session = reader.openSession()?;
    let channel = session.openBasicChannel(None, 0x00, &death_listener)?.unwrap();

    assert!(channel.isBasicChannel()?);
    assert!(!channel.isClosed()?);

    let response = channel.transmit(&[0x00, 0x00, 0x00, 0x00, 0x00])?;
    assert_eq!(response, vec![0x90, 0x00]);

    channel.close()?;

    assert!(channel.isClosed()?);

    Ok(())
}

#[gtest]
fn open_logical_channel_before_basic() -> Result<()> {
    init();

    let mut seq = Sequence::new();
    let (se, on_state_change) = build_mock_se(|mock| {
        mock.expect_isCardPresent().times(1).in_sequence(&mut seq).returning(|| Ok(true));
        // No open channel messages are sent to the SE.
    });
    let death_listener = TestListener::new_binder();

    let reader = AidlReader::new_native_binder(&reader_name("ESE0"), se.clone())?;
    on_state_change(true, "Hello")?;

    let session = reader.openSession()?;
    let err = session.openLogicalChannel(None, 0x00, &death_listener).unwrap_err();
    assert_eq!(err.exception_code(), ExceptionCode::ILLEGAL_STATE);
    assert!(err.get_description().contains("Can't open logical channel before basic channel"));

    Ok(())
}

#[gtest]
fn open_logical_channel() -> Result<()> {
    init();

    let mut seq = Sequence::new();
    let (se, on_state_change) = build_mock_se(|mock| {
        mock.expect_isCardPresent().times(1).in_sequence(&mut seq).returning(|| Ok(true));
        mock.expect_openBasicChannel().times(1).in_sequence(&mut seq).returning(|_, _| Ok(vec![]));
        mock.expect_openLogicalChannel().times(1).in_sequence(&mut seq).returning(|_, _| {
            Ok(LogicalChannelResponse { channelNumber: 1, selectResponse: vec![] })
        });
    });
    let death_listener = TestListener::new_binder();

    let reader = AidlReader::new_native_binder(&reader_name("ESE0"), se.clone())?;
    on_state_change(true, "Hello")?;

    let session = reader.openSession()?;

    session.openBasicChannel(None, 0x00, &death_listener)?;
    session.openLogicalChannel(None, 0x00, &death_listener)?;

    Ok(())
}

#[gtest]
fn close_session_channels() -> Result<()> {
    init();

    let mut seq = Sequence::new();
    let (se, on_state_change) = build_mock_se(|mock| {
        mock.expect_isCardPresent().times(1).in_sequence(&mut seq).returning(|| Ok(true));
        mock.expect_openBasicChannel().times(1).in_sequence(&mut seq).returning(|_, _| Ok(vec![]));
        mock.expect_openLogicalChannel().times(1).in_sequence(&mut seq).returning(|_, _| {
            Ok(LogicalChannelResponse { channelNumber: 1, selectResponse: vec![] })
        });
        // Close channel 1
        mock.expect_closeChannel()
            .with(mp::eq(1))
            .times(1)
            .in_sequence(&mut seq)
            .returning(|c| Ok(()));
        // Select default AID
        mock.expect_transmit()
            .withf(|apdu| apdu == [0x00, 0xA4, 0x04, 0x00, 0x00])
            .times(1)
            .in_sequence(&mut seq)
            .returning(|apdu| Ok(vec![0x90, 0x00]));
        // Close channel 0
        mock.expect_closeChannel()
            .with(mp::eq(0))
            .times(1)
            .in_sequence(&mut seq)
            .returning(|c| Ok(()));
    });
    let death_listener = TestListener::new_binder();

    let reader = AidlReader::new_native_binder(&reader_name("ESE0"), se.clone())?;
    on_state_change(true, "Hello")?;

    let session = reader.openSession()?;

    let basic_channel = session.openBasicChannel(None, 0x00, &death_listener)?.unwrap();
    let logical_channel = session.openLogicalChannel(None, 0x00, &death_listener)?.unwrap();

    assert!(!basic_channel.isClosed()?);
    assert!(!logical_channel.isClosed()?);

    session.closeChannels()?;

    assert!(basic_channel.isClosed()?);
    assert!(logical_channel.isClosed()?);

    assert!(!session.isClosed()?);
    session.close()?;
    assert!(session.isClosed()?);

    Ok(())
}

/// Build a mock SE, with expectations.
///
/// This function builds a mock SE and returns a binder handle to it, and a callback that can be
/// used to simulate state changes.
///
/// An expectation for the call to ISecureElement::init is added, so the callback can be set up.
/// Additional expectations can be set up in the function passed to `additional_expectations`.
fn build_mock_se(
    additional_expectations: impl FnOnce(&mut MockISecureElement),
) -> (Strong<dyn ISecureElement>, impl Fn(bool, &'static str) -> Result<()>) {
    let mut cb = Rc::new(RefCell::new(None));

    let mut se_mock = MockISecureElement::new();
    let mut callback_ref_for_closure = cb.clone();
    se_mock.expect_init().times(1).returning_st(move |cb| {
        callback_ref_for_closure.borrow_mut().replace(cb.clone());
        Ok(())
    });
    additional_expectations(&mut se_mock);

    let se = BnSecureElement::new_binder(se_mock, BinderFeatures::default());
    let callback = move |connected, debug_reason: &'static str| {
        cb.borrow().as_ref().unwrap().onStateChange(connected, debug_reason)
    };

    (se, callback)
}
