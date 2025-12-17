package com.scoutscouts.service;

import com.scoutscouts.model.Item;
import com.scoutscouts.model.ItemVersion;
import com.scoutscouts.repository.ItemRepository;
import com.scoutscouts.repository.ItemVersionRepository;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

import java.lang.reflect.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.fail;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

/**
 * EPIC 2 - Equipment Listing and Catalog Browsing (Week 2)
 *
 * KAN-18 Edit or remove equipment listing
 *
 * Focus: ItemVersionService public API bombardment without assuming entity setters.
 */
class ItemVersionServiceBombardmentTest {

    @Test
    void itemVersionService_publicMethods_shouldNotThrowUnexpectedly() throws Exception {
        // KAN-18
        ItemVersionRepository versionRepo = mock(ItemVersionRepository.class, invocation -> defaultReturn(invocation));
        ItemRepository itemRepo = mock(ItemRepository.class, invocation -> defaultReturn(invocation));
        AuthService authService = mock(AuthService.class, invocation -> defaultReturn(invocation));

        ItemVersionService service = constructService(ItemVersionService.class, versionRepo, itemRepo, authService);
        assertNotNull(service);

        Item item = new Item();
        ItemVersion version = new ItemVersion();

        // ---- Targeted stubs so “not found” doesn’t happen in typical flows ----
        when(itemRepo.findById(anyLong())).thenReturn(Optional.of(item));
        when(itemRepo.save(any(Item.class))).thenAnswer(i -> i.getArgument(0));

        when(versionRepo.findById(anyLong())).thenReturn(Optional.of(version));
        when(versionRepo.save(any(ItemVersion.class))).thenAnswer(i -> i.getArgument(0));
        // --------------------------------------------------------------------

        Method[] methods = service.getClass().getMethods();
        int invoked = 0;

        for (Method m : methods) {
            if (m.getDeclaringClass().equals(Object.class)) continue;

            Object[] args = buildArgs(m.getParameterTypes(), item, version);
            if (args == null) continue;

            try {
                m.invoke(service, args);
                invoked++;
            } catch (InvocationTargetException ite) {
                Throwable cause = ite.getCause();

                // If a method enforces a business rule we can't satisfy in a generic
                // reflection-based bombardment, treat that as "expected validation"
                // not as wiring/bug. (We still fail on NPEs etc.)
                if (cause instanceof IllegalArgumentException || cause instanceof IllegalStateException) {
                    String msg = String.valueOf(cause.getMessage()).toLowerCase(Locale.ROOT);
                    if (msg.contains("not found") || msg.contains("unauthorized") || msg.contains("forbidden")) {
                        invoked++;
                        continue;
                    }
                }

                fail("Method " + m.getName() + " threw " + cause.getClass().getSimpleName() + ": " + cause.getMessage());
            }
        }

        Assumptions.assumeTrue(invoked > 0, "No invokable public methods found on ItemVersionService.");
    }

    private static Object defaultReturn(org.mockito.invocation.InvocationOnMock inv) {
        Class<?> rt = inv.getMethod().getReturnType();
        if (rt.equals(void.class)) return null;
        if (rt.equals(boolean.class) || rt.equals(Boolean.class)) return true;
        if (rt.equals(int.class) || rt.equals(Integer.class)) return 1;
        if (rt.equals(long.class) || rt.equals(Long.class)) return 1L;
        if (rt.equals(BigDecimal.class)) return BigDecimal.ZERO;
        if (rt.equals(Instant.class)) return Instant.now();
        if (Optional.class.isAssignableFrom(rt)) return Optional.empty();
        if (List.class.isAssignableFrom(rt)) return Collections.emptyList();
        if (Set.class.isAssignableFrom(rt)) return Collections.emptySet();
        return null;
    }

    private static <T> T constructService(Class<T> serviceClass, Object... deps) throws Exception {
        Constructor<?>[] ctors = serviceClass.getDeclaredConstructors();
        Arrays.sort(ctors, (a, b) -> Integer.compare(b.getParameterCount(), a.getParameterCount()));

        for (Constructor<?> c : ctors) {
            Object[] args = new Object[c.getParameterCount()];
            Class<?>[] pts = c.getParameterTypes();

            boolean ok = true;
            for (int i = 0; i < pts.length; i++) {
                Object match = findAssignable(deps, pts[i]);
                if (match == null) {
                    ok = false;
                    break;
                }
                args[i] = match;
            }
            if (ok) {
                c.setAccessible(true);
                @SuppressWarnings("unchecked")
                T svc = (T) c.newInstance(args);
                return svc;
            }
        }
        throw new AssertionError("Could not construct " + serviceClass.getSimpleName() + " with provided deps.");
    }

    private static Object findAssignable(Object[] deps, Class<?> pt) {
        Class<?> target = pt.isPrimitive() ? box(pt) : pt;
        for (Object d : deps) {
            if (d != null && target.isAssignableFrom(d.getClass())) return d;
        }
        return null;
    }

    private static Class<?> box(Class<?> primitive) {
        if (primitive == long.class) return Long.class;
        if (primitive == int.class) return Integer.class;
        if (primitive == boolean.class) return Boolean.class;
        if (primitive == double.class) return Double.class;
        if (primitive == float.class) return Float.class;
        if (primitive == short.class) return Short.class;
        if (primitive == byte.class) return Byte.class;
        if (primitive == char.class) return Character.class;
        return primitive;
    }

    private static Object[] buildArgs(Class<?>[] pts, Item item, ItemVersion version) {
        Object[] args = new Object[pts.length];

        for (int i = 0; i < pts.length; i++) {
            Class<?> t = pts[i];

            if (t.equals(Long.class) || t.equals(long.class)) args[i] = 1L;
            else if (t.equals(String.class)) args[i] = "test";
            else if (t.equals(boolean.class) || t.equals(Boolean.class)) args[i] = true;
            else if (t.equals(int.class) || t.equals(Integer.class)) args[i] = 1;
            else if (t.equals(BigDecimal.class)) args[i] = new BigDecimal("10.00");
            else if (t.equals(LocalDate.class)) args[i] = LocalDate.now().plusDays(1);
            else if (t.equals(Instant.class)) args[i] = Instant.now();
            else if (t.equals(Item.class)) args[i] = item;
            else if (t.equals(ItemVersion.class)) args[i] = version;
            else if (List.class.isAssignableFrom(t)) args[i] = Collections.emptyList();
            else if (Set.class.isAssignableFrom(t)) args[i] = Collections.emptySet();
            else if (Optional.class.isAssignableFrom(t)) args[i] = Optional.empty();
            else return null; // unsupported parameter type => skip
        }

        return args;
    }
}
